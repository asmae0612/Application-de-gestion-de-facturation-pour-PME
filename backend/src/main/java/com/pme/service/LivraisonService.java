package com.pme.service;

import com.pme.domain.*;
import com.pme.exception.AppException;
import com.pme.orm.Transaction;
import com.pme.repository.*;

import javax.sql.DataSource;
import java.sql.Connection;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class LivraisonService {

    // On ne livre que si la commande est en préparation ou déjà partiellement livrée
    private static final Set<String> ETATS_LIVRABLES = Set.of("EN_PREPARATION", "PARTIELLEMENT_LIVREE");

    private final DataSource ds;
    private final CommandeRepository commandeRepo;
    private final CommandeLigneRepository ligneRepo;
    private final BonLivraisonRepository blRepo;
    private final BonLivraisonLigneRepository blLigneRepo;
    private final PrestationRepository prestationRepo;
    private final ClientRepository clientRepo;
    private final ProduitRepository produitRepo;
    private final StockService stockService;
    private final AuditService audit;

    public LivraisonService(DataSource ds, CommandeRepository commandeRepo, ClientRepository clientRepo,
                            StockService stockService, AuditService audit) {
        this.ds = ds;
        this.commandeRepo = commandeRepo;
        this.clientRepo = clientRepo;
        this.stockService = stockService;
        this.audit = audit;
        this.ligneRepo = new CommandeLigneRepository(ds);
        this.blRepo = new BonLivraisonRepository(ds);
        this.blLigneRepo = new BonLivraisonLigneRepository(ds);
        this.prestationRepo = new PrestationRepository(ds);
        this.produitRepo = new ProduitRepository(ds);
    }

    // ---------- Lecture ----------

    public List<BonLivraison> parCommande(int commandeId) {
        List<BonLivraison> bons = blRepo.findByCommande(commandeId);
        for (BonLivraison b : bons) b.setLignes(blLigneRepo.findByBon(b.getId()));
        return bons;
    }

    public BonLivraison findById(int id) {
        BonLivraison b = blRepo.findById(id)
                .orElseThrow(() -> new AppException(404, "Bon de livraison introuvable : " + id));
        b.setLignes(blLigneRepo.findByBon(id));
        return b;
    }

    public List<Prestation> prestations(int commandeId) {
        Set<Integer> idsLignes = new java.util.HashSet<>();
        for (CommandeLigne l : ligneRepo.findByCommande(commandeId)) idsLignes.add(l.getId());
        return prestationRepo.findAll().stream()
                .filter(p -> idsLignes.contains(p.getCommandeLigneId()))
                .toList();
    }

    // ---------- Livraison de produits ----------

    public BonLivraison livrer(int commandeId, BonLivraison demande, Integer userId) {
        Commande cmd = commandeLivrable(commandeId);

        if (demande.getLignes() == null || demande.getLignes().isEmpty())
            throw new AppException(400, "Aucune ligne à livrer");

        String adresse = demande.getAdresseLivraison();
        if (adresse == null || adresse.isBlank()) {
            Client client = clientRepo.findById(cmd.getClientId()).orElse(null);
            adresse = client == null ? null : client.getAdresse();
        }
        if (adresse == null || adresse.isBlank())
            throw new AppException(400, "adresseLivraison obligatoire (le client n'a pas d'adresse)");

        BonLivraison bl = new BonLivraison();
        bl.setCommandeId(commandeId);
        bl.setDateLivraison(LocalDate.now());
        bl.setAdresseLivraison(adresse);
        bl.setCreatedAt(LocalDateTime.now());
        bl.setNumero("T" + System.nanoTime());

        // bon + lignes + sortie de stock + état de la commande : tout réussit ou tout est annulé
        BonLivraison saved = Transaction.run(ds, conn -> {
            blRepo.save(conn, bl);
            bl.setNumero(String.format("BL-%d-%04d", LocalDate.now().getYear(), bl.getId()));
            blRepo.save(conn, bl);

            List<BonLivraisonLigne> enregistrees = new ArrayList<>();
            for (BonLivraisonLigne dem : demande.getLignes()) {
                CommandeLigne l = ligneDeLaCommande(conn, dem.getCommandeLigneId(), commandeId);
                if (l.getProduitId() == null)
                    throw new AppException(400, "Ligne " + l.getId() + " : c'est un service, utilisez les prestations");

                int q = quantiteValide(dem.getQuantiteLivree(), l);

                BonLivraisonLigne bll = new BonLivraisonLigne();
                bll.setBonLivraisonId(bl.getId());
                bll.setCommandeLigneId(l.getId());
                bll.setQuantiteLivree(q);
                blLigneRepo.save(conn, bll);
                enregistrees.add(bll);

                sortirDuStock(conn, l, q, bl);
                avancerLigne(conn, l, q);
            }
            majEtatCommande(conn, cmd);
            bl.setLignes(enregistrees);
            return bl;
        });

        audit.log(userId, "LIVRAISON", "COMMANDE", commandeId,
                "Bon " + saved.getNumero() + " pour commande " + cmd.getNumero());
        return saved;
    }

    // ---------- Prestation de service ----------

    public Prestation enregistrerPrestation(int commandeId, Prestation p, Integer userId) {
        Commande cmd = commandeLivrable(commandeId);

        Prestation saved = Transaction.run(ds, conn -> {
            CommandeLigne l = ligneDeLaCommande(conn, p.getCommandeLigneId(), commandeId);
            if (l.getServiceId() == null)
                throw new AppException(400, "Cette ligne n'est pas un service");

            int q = quantiteValide(p.getQuantite(), l);

            p.setId(null);
            p.setQuantite(q);
            if (p.getDatePrestation() == null) p.setDatePrestation(LocalDate.now());
            p.setCreatedAt(LocalDateTime.now());
            prestationRepo.save(conn, p);

            avancerLigne(conn, l, q);
            majEtatCommande(conn, cmd);

            boolean total = l.getQuantiteLivree().equals(l.getQuantiteCommandee());
            p.setStatut(total ? "REALISEE_TOTALEMENT" : "REALISEE_PARTIELLEMENT");
            return p;
        });

        audit.log(userId, "PRESTATION", "COMMANDE", commandeId,
                "Prestation sur ligne " + saved.getCommandeLigneId() + " (" + saved.getStatut() + ")");
        return saved;
    }

    // ---------- Méthodes privées ----------

    private Commande commandeLivrable(int commandeId) {
        Commande cmd = commandeRepo.findById(commandeId)
                .orElseThrow(() -> new AppException(404, "Commande introuvable : " + commandeId));
        if (!ETATS_LIVRABLES.contains(cmd.getEtat()))
            throw new AppException(400, "La commande doit être EN_PREPARATION ou PARTIELLEMENT_LIVREE (état actuel : "
                    + cmd.getEtat() + ")");
        return cmd;
    }

    private CommandeLigne ligneDeLaCommande(Connection conn, Integer ligneId, int commandeId) {
        if (ligneId == null) throw new AppException(400, "commandeLigneId obligatoire");
        CommandeLigne l = ligneRepo.findById(conn, ligneId)
                .orElseThrow(() -> new AppException(404, "Ligne de commande introuvable : " + ligneId));
        if (!l.getCommandeId().equals(commandeId))
            throw new AppException(400, "La ligne " + ligneId + " n'appartient pas à cette commande");
        return l;
    }

    // La quantité doit être positive et ne pas dépasser le reste à livrer
    private int quantiteValide(Integer q, CommandeLigne l) {
        if (q == null || q <= 0) throw new AppException(400, "La quantité doit être positive");
        int reste = l.getQuantiteCommandee() - l.getQuantiteLivree();
        if (q > reste)
            throw new AppException(400, "Ligne " + l.getId() + " : reste à livrer = " + reste);
        return q;
    }

    // Mouvement de sortie dans la MÊME transaction (stock jamais négatif)
    private void sortirDuStock(Connection conn, CommandeLigne l, int q, BonLivraison bl) {
        Produit p = produitRepo.findById(conn, l.getProduitId())
                .orElseThrow(() -> new AppException(404, "Produit introuvable : " + l.getProduitId()));
        if (!Boolean.TRUE.equals(p.getGereEnStock())) return;

        MouvementStock m = new MouvementStock();
        m.setProduitId(l.getProduitId());
        m.setNature("SORTIE");
        m.setQuantite(q);
        m.setReferenceType("LIVRAISON");
        m.setReferenceId(bl.getId());
        m.setCommentaire(bl.getNumero());
        stockService.enregistrer(conn, m);
    }

    private void avancerLigne(Connection conn, CommandeLigne l, int q) {
        l.setQuantiteLivree(l.getQuantiteLivree() + q);
        l.setEtat(l.getQuantiteLivree().equals(l.getQuantiteCommandee()) ? "LIVREE" : "PARTIELLE");
        ligneRepo.save(conn, l);
    }

    // Toutes les lignes livrées => LIVREE, sinon PARTIELLEMENT_LIVREE
    private void majEtatCommande(Connection conn, Commande cmd) {
        boolean tout = ligneRepo.findAll(conn).stream()
                .filter(l -> l.getCommandeId().equals(cmd.getId()))
                .allMatch(l -> l.getQuantiteLivree().equals(l.getQuantiteCommandee()));
        cmd.setEtat(tout ? "LIVREE" : "PARTIELLEMENT_LIVREE");
        cmd.setUpdatedAt(LocalDateTime.now());
        commandeRepo.save(conn, cmd);
    }
}