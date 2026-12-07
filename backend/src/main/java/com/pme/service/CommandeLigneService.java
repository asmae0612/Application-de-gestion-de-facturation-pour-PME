package com.pme.service;

import com.pme.domain.Commande;
import com.pme.domain.CommandeLigne;
import com.pme.domain.Produit;
import com.pme.exception.AppException;
import com.pme.orm.Transaction;
import com.pme.repository.CommandeLigneRepository;
import com.pme.repository.CommandeRepository;
import com.pme.repository.ProduitRepository;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class CommandeLigneService {

    private static final BigDecimal CENT = new BigDecimal("100");

    private final CommandeRepository commandeRepo;
    private final CommandeLigneRepository ligneRepo;
    private final ProduitRepository produitRepo;
    private final DataSource ds;
    private final AuditService auditService;

    public CommandeLigneService(CommandeRepository commandeRepo, CommandeLigneRepository ligneRepo,
                                ProduitRepository produitRepo, DataSource ds, AuditService auditService) {
        this.commandeRepo = commandeRepo;
        this.ligneRepo = ligneRepo;
        this.produitRepo = produitRepo;
        this.ds = ds;
        this.auditService = auditService;
    }

    // ---------- Lecture ----------

    public List<CommandeLigne> findByCommande(int commandeId) {
        commandeRepo.findById(commandeId)
                .orElseThrow(() -> new AppException(404, "Commande introuvable : " + commandeId));
        return ligneRepo.findByCommande(commandeId);
    }

    // ---------- Ajout ----------

    public Commande ajouter(int commandeId, CommandeLigne data, Integer userId) {
        Transaction.run(ds, conn -> {
            Commande c = enAttente(conn, commandeId);
            List<CommandeLigne> lignes = new ArrayList<>(ligneRepo.findByCommande(commandeId));

            data.setId(null);
            data.setCommandeId(commandeId);
            data.setQuantiteLivree(0);
            completer(conn, data);
            calculer(data);
            data.setEtat(etatStock(conn, data));
            ligneRepo.save(conn, data);

            lignes.add(data);
            recalculer(conn, c, lignes);
            return c;
        });

        audit(userId, "AJOUT_LIGNE", commandeId, "Ligne ajoutee : " + data.getDesignation());
        return charger(commandeId);
    }

    // ---------- Modification ----------

    public Commande modifier(int commandeId, int ligneId, CommandeLigne data, Integer userId) {
        Transaction.run(ds, conn -> {
            Commande c = enAttente(conn, commandeId);
            CommandeLigne l = trouver(conn, commandeId, ligneId);

            if (data.getDesignation() != null && !data.getDesignation().isBlank()) l.setDesignation(data.getDesignation());
            if (data.getQuantiteCommandee() != null) l.setQuantiteCommandee(data.getQuantiteCommandee());
            if (data.getPrixUnitaire() != null) l.setPrixUnitaire(data.getPrixUnitaire());
            if (data.getRemise() != null) l.setRemise(data.getRemise());
            if (data.getTauxTva() != null) l.setTauxTva(data.getTauxTva());

            completer(conn, l);
            calculer(l);
            l.setEtat(etatStock(conn, l));
            ligneRepo.save(conn, l);

            List<CommandeLigne> lignes = ligneRepo.findByCommande(commandeId).stream()
                    .map(x -> x.getId().equals(l.getId()) ? l : x)
                    .toList();
            recalculer(conn, c, lignes);
            return c;
        });

        audit(userId, "MODIF_LIGNE", commandeId, "Ligne " + ligneId + " modifiee");
        return charger(commandeId);
    }

    // ---------- Suppression ----------

    public Commande supprimer(int commandeId, int ligneId, Integer userId) {
        Transaction.run(ds, conn -> {
            Commande c = enAttente(conn, commandeId);
            trouver(conn, commandeId, ligneId);

            List<CommandeLigne> restantes = ligneRepo.findByCommande(commandeId).stream()
                    .filter(x -> !x.getId().equals(ligneId))
                    .toList();
            if (restantes.isEmpty())
                throw new AppException(400, "Une commande doit garder au moins une ligne");

            ligneRepo.deleteById(conn, ligneId);
            recalculer(conn, c, restantes);
            return c;
        });

        audit(userId, "SUPPR_LIGNE", commandeId, "Ligne " + ligneId + " supprimee");
        return charger(commandeId);
    }

    // ---------- Méthodes privées ----------

    // Les lignes ne se modifient que tant que la commande est EN_ATTENTE
    private Commande enAttente(Connection conn, int commandeId) {
        Commande c = commandeRepo.findById(conn, commandeId)
                .orElseThrow(() -> new AppException(404, "Commande introuvable : " + commandeId));
        if (!"EN_ATTENTE".equals(c.getEtat()))
            throw new AppException(409, "Commande " + c.getEtat() + " : ses lignes ne sont plus modifiables");
        return c;
    }

    private CommandeLigne trouver(Connection conn, int commandeId, int ligneId) {
        return ligneRepo.findById(conn, ligneId)
                .filter(l -> l.getCommandeId() != null && l.getCommandeId() == commandeId)
                .orElseThrow(() -> new AppException(404, "Ligne introuvable : " + ligneId));
    }

    // Vérifie une ligne et complète ce qui manque depuis le produit
    private void completer(Connection conn, CommandeLigne l) {
        if ((l.getProduitId() == null) == (l.getServiceId() == null))
            throw new AppException(400, "Une ligne doit avoir un produitId OU un serviceId");
        if (l.getQuantiteCommandee() == null || l.getQuantiteCommandee() <= 0)
            throw new AppException(400, "La quantité doit être positive");

        if (l.getProduitId() != null) {
            Produit p = produitRepo.findById(conn, l.getProduitId())
                    .orElseThrow(() -> new AppException(404, "Produit introuvable : " + l.getProduitId()));
            if (l.getDesignation() == null || l.getDesignation().isBlank()) l.setDesignation(p.getNom());
            if (l.getPrixUnitaire() == null) l.setPrixUnitaire(p.getPrixVente());
            if (l.getTauxTva() == null) l.setTauxTva(p.getTauxTva());
        }
        if (l.getDesignation() == null || l.getDesignation().isBlank())
            throw new AppException(400, "designation obligatoire");
        if (l.getPrixUnitaire() == null) throw new AppException(400, "prixUnitaire obligatoire");
        if (l.getTauxTva() == null) throw new AppException(400, "tauxTva obligatoire");
        if (l.getRemise() == null) l.setRemise(BigDecimal.ZERO);

        // Plus de 20 pièces : 10 % minimum
        BigDecimal remiseGros = new BigDecimal("10");
        if (l.getQuantiteCommandee() > 20 && l.getRemise().compareTo(remiseGros) < 0) {
            l.setRemise(remiseGros);
        }
    }

    private void calculer(CommandeLigne l) {
        BigDecimal ligneHt = l.getPrixUnitaire()
                .multiply(BigDecimal.valueOf(l.getQuantiteCommandee()))
                .multiply(CENT.subtract(l.getRemise()))
                .divide(CENT, 2, RoundingMode.HALF_UP);
        l.setTotalHt(ligneHt);
    }

    // DISPONIBLE, PARTIELLE ou INDISPONIBLE selon le stock
    private String etatStock(Connection conn, CommandeLigne l) {
        if (l.getProduitId() == null) return "DISPONIBLE";            // service : pas de stock
        Produit p = produitRepo.findById(conn, l.getProduitId()).orElse(null);
        if (p == null || !Boolean.TRUE.equals(p.getGereEnStock())) return "DISPONIBLE";

        int reste = l.getQuantiteCommandee() - (l.getQuantiteLivree() == null ? 0 : l.getQuantiteLivree());
        int stock = p.getQuantiteStock() == null ? 0 : p.getQuantiteStock();
        if (stock >= reste) return "DISPONIBLE";
        if (stock > 0) return "PARTIELLE";
        return "INDISPONIBLE";
    }

    private void recalculer(Connection conn, Commande c, List<CommandeLigne> lignes) {
        BigDecimal ht = BigDecimal.ZERO;
        BigDecimal tva = BigDecimal.ZERO;
        for (CommandeLigne l : lignes) {
            ht = ht.add(l.getTotalHt());
            tva = tva.add(l.getTotalHt().multiply(l.getTauxTva()).divide(CENT, 2, RoundingMode.HALF_UP));
        }
        c.setTotalHt(ht);
        c.setTotalTva(tva);
        c.setTotalTtc(ht.add(tva));
        c.setUpdatedAt(LocalDateTime.now());
        c.setLignes(lignes);
        commandeRepo.save(conn, c);
    }

    private Commande charger(int commandeId) {
        Commande c = commandeRepo.findById(commandeId)
                .orElseThrow(() -> new AppException(404, "Commande introuvable : " + commandeId));
        c.setLignes(ligneRepo.findByCommande(commandeId));
        return c;
    }

    private void audit(Integer userId, String action, Integer id, String message) {
        if (auditService != null) auditService.log(userId, action, "COMMANDE", id, message);
    }
}