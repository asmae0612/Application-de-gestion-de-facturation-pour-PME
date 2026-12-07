package com.pme.service;

import com.pme.domain.Commande;
import com.pme.domain.CommandeLigne;
import com.pme.domain.Facture;
import com.pme.domain.FactureLigne;
import com.pme.exception.AppException;
import com.pme.orm.Transaction;
import com.pme.repository.CommandeLigneRepository;
import com.pme.repository.CommandeRepository;
import com.pme.repository.FactureLigneRepository;
import com.pme.repository.FactureRepository;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class FactureService {

    private final FactureRepository factureRepo;
    private final FactureLigneRepository ligneRepo;
    private final CommandeRepository commandeRepo;
    private final CommandeLigneRepository commandeLigneRepo;
    private final DataSource ds;
    private final AuditService auditService;

    public FactureService(FactureRepository factureRepo, FactureLigneRepository ligneRepo,
                          CommandeRepository commandeRepo, CommandeLigneRepository commandeLigneRepo,
                          DataSource ds, AuditService auditService) {
        this.factureRepo = factureRepo;
        this.ligneRepo = ligneRepo;
        this.commandeRepo = commandeRepo;
        this.commandeLigneRepo = commandeLigneRepo;
        this.ds = ds;
        this.auditService = auditService;
    }

    // ---------- Lecture ----------

    public List<Facture> findAll(String statut, Integer clientId) {
        List<Facture> res = (statut != null && !statut.isBlank())
                ? factureRepo.findByStatut(statut)
                : factureRepo.findAll();
        return res.stream()
                .filter(f -> clientId == null || clientId.equals(f.getClientId()))
                .sorted(Comparator.comparing(Facture::getId).reversed())
                .toList();
    }

    public Facture findById(int id) {
        Facture f = factureRepo.findById(id)
                .orElseThrow(() -> new AppException(404, "Facture introuvable : " + id));
        f.setLignes(ligneRepo.findByFacture(id));
        return f;
    }

    public List<Facture> creances() {
        return factureRepo.findCreances();
    }

    // ---------- Création depuis une commande livrée (brouillon) ----------

    public Facture creerDepuisCommande(int commandeId, int delaiJours, Integer userId) {
        if (delaiJours < 0) throw new AppException(400, "Le délai de paiement doit être positif");

        // facture + lignes + totaux : tout réussit ou tout est annulé
        Facture created = Transaction.run(ds, conn -> {
            Commande cmd = commandeRepo.findById(conn, commandeId)
                    .orElseThrow(() -> new AppException(404, "Commande introuvable : " + commandeId));

            if (!"LIVREE".equals(cmd.getEtat()))
                throw new AppException(400, "Seule une commande LIVREE peut être facturée (état actuel : " + cmd.getEtat() + ")");
            if (factureRepo.findActiveByCommande(commandeId).isPresent())
                throw new AppException(409, "Cette commande a déjà une facture");

            List<CommandeLigne> lignesCommande = commandeLigneRepo.findByCommande(commandeId);
            if (lignesCommande.isEmpty())
                throw new AppException(400, "La commande n'a aucune ligne");

            Facture f = new Facture();
            f.setNumero("T" + System.nanoTime());
            f.setCommandeId(commandeId);
            f.setClientId(cmd.getClientId());
            f.setDateEmission(LocalDate.now());
            f.setDateEcheance(LocalDate.now().plusDays(delaiJours));
            f.setStatut("BROUILLON");
            factureRepo.save(conn, f);
            f.setNumero(String.format("FAC-%d-%04d", LocalDate.now().getYear(), f.getId()));

            appliquerLignes(conn, f, lignesCommande);
            factureRepo.save(conn, f);
            return f;
        });

        audit(userId, "CREATE", created.getId(),
                "Creation facture " + created.getNumero() + " depuis commande " + commandeId);
        return created;
    }

    // ---------- Validation = verrouillage ----------

    public Facture valider(int id, Integer userId) {
        Facture validated = Transaction.run(ds, conn -> {
            Facture f = factureRepo.findById(conn, id)
                    .orElseThrow(() -> new AppException(404, "Facture introuvable : " + id));

            if (!"BROUILLON".equals(f.getStatut()))
                throw new AppException(409, "Facture déjà validée");
            if (f.getMontantTtc() == null || f.getMontantTtc().signum() <= 0)
                throw new AppException(400, "Facture vide (total = 0)");

            f.setStatut("VALIDEE");
            factureRepo.save(conn, f);

            // La commande passe à FACTUREE (transition LIVREE -> FACTUREE de CommandeService)
            Commande cmd = commandeRepo.findById(conn, f.getCommandeId()).orElse(null);
            if (cmd != null && "LIVREE".equals(cmd.getEtat())) {
                cmd.setEtat("FACTUREE");
                cmd.setUpdatedAt(LocalDateTime.now());
                commandeRepo.save(conn, cmd);
            }
            return f;
        });

        audit(userId, "VALIDER", id, "Validation facture " + validated.getNumero() + " (verrouillée)");
        return findById(id);
    }

    // ---------- Méthodes privées ----------

    // Crée les lignes de facture à partir des lignes de commande et calcule les totaux
    private void appliquerLignes(Connection conn, Facture f, List<CommandeLigne> lignesCommande) {
        BigDecimal cent = new BigDecimal("100");
        BigDecimal ht = BigDecimal.ZERO;
        BigDecimal tva = BigDecimal.ZERO;
        List<FactureLigne> enregistrees = new ArrayList<>();

        for (CommandeLigne cl : lignesCommande) {
            FactureLigne l = new FactureLigne();
            l.setFactureId(f.getId());
            l.setProduitId(cl.getProduitId());
            l.setServiceId(cl.getServiceId());
            l.setDesignation(cl.getDesignation());

            // On facture ce qui a été livré ; pour un service (rien de livré), la quantité commandée
            int qte = (cl.getQuantiteLivree() != null && cl.getQuantiteLivree() > 0)
                    ? cl.getQuantiteLivree() : cl.getQuantiteCommandee();
            BigDecimal remise = cl.getRemise() != null ? cl.getRemise() : BigDecimal.ZERO;

            l.setQuantite(qte);
            l.setPrixUnitaire(cl.getPrixUnitaire());
            l.setRemise(remise);
            l.setTauxTva(cl.getTauxTva());

            // total HT de la ligne = prix x quantité x (1 - remise %)
            BigDecimal ligneHt = cl.getPrixUnitaire()
                    .multiply(BigDecimal.valueOf(qte))
                    .multiply(cent.subtract(remise))
                    .divide(cent, 2, RoundingMode.HALF_UP);
            l.setTotalHt(ligneHt);
            ligneRepo.save(conn, l);

            ht = ht.add(ligneHt);
            tva = tva.add(ligneHt.multiply(cl.getTauxTva()).divide(cent, 2, RoundingMode.HALF_UP));
            enregistrees.add(l);
        }
        f.setMontantHt(ht);
        f.setMontantTva(tva);
        f.setMontantTtc(ht.add(tva));
        f.setLignes(enregistrees);
    }

    private void audit(Integer userId, String action, Integer id, String message) {
        if (auditService != null) auditService.log(userId, action, "FACTURE", id, message);
    }
}