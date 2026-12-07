package com.pme.service;

import com.pme.domain.*;
import com.pme.exception.AppException;
import com.pme.orm.Transaction;
import com.pme.repository.*;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class CommandeService {

    // Transitions autorisées : état actuel -> états suivants possibles
    private static final Map<String, Set<String>> TRANSITIONS = Map.of(
            "EN_ATTENTE", Set.of("CONFIRMEE", "ANNULEE"),
            "CONFIRMEE", Set.of("EN_PREPARATION", "ANNULEE"),
            "EN_PREPARATION", Set.of("PARTIELLEMENT_LIVREE", "LIVREE", "ANNULEE"),
            "PARTIELLEMENT_LIVREE", Set.of("LIVREE"),
            "LIVREE", Set.of("FACTUREE"),
            "FACTUREE", Set.of(),
            "ANNULEE", Set.of()
    );

    private final CommandeRepository repo;
    private final CommandeLigneRepository ligneRepo;
    private final ProduitRepository produitRepo;
    private final ClientRepository clientRepo;
    private final DevisService devisService;
    private final DataSource ds;
    private final AuditService audit;

    public CommandeService(CommandeRepository repo, ClientRepository clientRepo,
                           DevisService devisService, DataSource ds, AuditService audit) {
        this.repo = repo;
        this.clientRepo = clientRepo;
        this.devisService = devisService;
        this.ds = ds;
        this.audit = audit;
        this.ligneRepo = new CommandeLigneRepository(ds);
        this.produitRepo = new ProduitRepository(ds);
    }

    // ---------- Lecture ----------

    public List<Commande> findAll() {
        return repo.findAll();
    }

    public Commande findById(int id) {
        Commande c = repo.findById(id)
                .orElseThrow(() -> new AppException(404, "Commande introuvable : " + id));
        c.setLignes(ligneRepo.findByCommande(id));
        return c;
    }

    // ---------- Création depuis un devis accepté ----------

    public Commande creerDepuisDevis(int devisId, Integer userId) {
        Devis d = devisService.findById(devisId);
        if (!"ACCEPTE".equals(d.getEtat()))
            throw new AppException(400, "Le devis doit être ACCEPTE pour devenir une commande");
        if (repo.findByDevis(devisId).isPresent())
            throw new AppException(400, "Ce devis a déjà été transformé en commande");

        Commande c = new Commande();
        c.setClientId(d.getClientId());
        c.setDevisId(devisId);

        List<CommandeLigne> lignes = new ArrayList<>();
        for (DevisLigne dl : d.getLignes()) {
            CommandeLigne l = new CommandeLigne();
            l.setProduitId(dl.getProduitId());
            l.setServiceId(dl.getServiceId());
            l.setDesignation(dl.getDesignation());
            l.setQuantiteCommandee(dl.getQuantite());
            l.setPrixUnitaire(dl.getPrixUnitaire());
            l.setRemise(dl.getRemise());
            l.setTauxTva(dl.getTauxTva());
            lignes.add(l);
        }
        return enregistrer(c, lignes, userId);
    }

    // ---------- Création directe ----------

    public Commande create(Commande c, Integer userId) {
        if (c.getClientId() == null) throw new AppException(400, "clientId obligatoire");
        if (c.getLignes() == null || c.getLignes().isEmpty())
            throw new AppException(400, "Une commande doit avoir au moins une ligne");
        c.setDevisId(null);
        return enregistrer(c, c.getLignes(), userId);
    }

    // ---------- Changement d'état ----------

    public Commande changeEtat(int id, String nouvelEtat, Integer userId) {
        Commande c = findById(id);

        // FACTUREE se met automatiquement quand la facture est validée (FactureService.valider)
        if ("FACTUREE".equals(nouvelEtat))
            throw new AppException(400, "L'état FACTUREE se met automatiquement à la validation de la facture");

        Set<String> suivants = TRANSITIONS.get(c.getEtat());
        if (nouvelEtat == null || suivants == null || !suivants.contains(nouvelEtat))
            throw new AppException(400, "Passage impossible : " + c.getEtat() + " -> " + nouvelEtat);

        c.setEtat(nouvelEtat);
        c.setUpdatedAt(LocalDateTime.now());

        Commande saved = Transaction.run(ds, conn -> {
            // À la confirmation / préparation : on revérifie le stock
            if (nouvelEtat.equals("CONFIRMEE") || nouvelEtat.equals("EN_PREPARATION")) {
                for (CommandeLigne l : c.getLignes()) {
                    l.setEtat(etatStock(conn, l));
                    ligneRepo.save(conn, l);
                }
            }
            repo.save(conn, c);
            return c;
        });

        audit.log(userId, "CHANGE_ETAT", "COMMANDE", id, saved.getNumero() + " -> " + nouvelEtat);
        return saved;
    }

    // ---------- Méthodes privées ----------

    // Enregistre la commande, ses lignes et les totaux dans UNE transaction
    private Commande enregistrer(Commande c, List<CommandeLigne> lignes, Integer userId) {
        clientRepo.findById(c.getClientId())
                .orElseThrow(() -> new AppException(404, "Client introuvable : " + c.getClientId()));

        LocalDateTime now = LocalDateTime.now();
        c.setId(null);
        c.setNumero("T" + System.nanoTime());
        c.setDateCommande(LocalDate.now());
        c.setEtat("EN_ATTENTE");
        c.setCreatedAt(now);
        c.setUpdatedAt(now);

        Commande saved = Transaction.run(ds, conn -> {
            repo.save(conn, c);
            c.setNumero(String.format("CMD-%03d", c.getId()));

            BigDecimal cent = new BigDecimal("100");
            BigDecimal ht = BigDecimal.ZERO;
            BigDecimal tva = BigDecimal.ZERO;
            List<CommandeLigne> enregistrees = new ArrayList<>();

            for (CommandeLigne l : lignes) {
                completer(conn, l);
                BigDecimal ligneHt = l.getPrixUnitaire()
                        .multiply(BigDecimal.valueOf(l.getQuantiteCommandee()))
                        .multiply(cent.subtract(l.getRemise()))
                        .divide(cent, 2, RoundingMode.HALF_UP);

                l.setId(null);
                l.setCommandeId(c.getId());
                l.setQuantiteLivree(0);
                l.setTotalHt(ligneHt);
                l.setEtat(etatStock(conn, l));     // vérification du stock
                ligneRepo.save(conn, l);

                ht = ht.add(ligneHt);
                tva = tva.add(ligneHt.multiply(l.getTauxTva()).divide(cent, 2, RoundingMode.HALF_UP));
                enregistrees.add(l);
            }
            c.setTotalHt(ht);
            c.setTotalTva(tva);
            c.setTotalTtc(ht.add(tva));
            c.setLignes(enregistrees);
            repo.save(conn, c);
            return c;
        });

        audit.log(userId, "CREATE", "COMMANDE", saved.getId(),
                "Creation commande " + saved.getNumero() + " pour client " + saved.getClientId());
        return saved;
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
}