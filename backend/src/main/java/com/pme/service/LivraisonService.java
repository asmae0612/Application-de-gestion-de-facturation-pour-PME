package com.pme.service;

import com.pme.domain.BonLivraison;
import com.pme.domain.BonLivraisonLigne;
import com.pme.domain.Commande;
import com.pme.domain.CommandeLigne;
import com.pme.domain.MouvementStock;
import com.pme.domain.Prestation;
import com.pme.exception.AppException;
import com.pme.repository.BonLivraisonLigneRepository;
import com.pme.repository.BonLivraisonRepository;
import com.pme.repository.CommandeRepository;
import com.pme.repository.PrestationRepository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class LivraisonService {

    private static final Set<String> ETATS_LIVRABLES = Set.of("EN_PREPARATION", "PARTIELLEMENT_LIVREE");

    private final DataSource ds;
    private final CommandeRepository commandeRepo;
    private final BonLivraisonRepository blRepo;
    private final BonLivraisonLigneRepository blLigneRepo;
    private final PrestationRepository prestationRepo;
    private final StockService stockService;
    private final AuditService audit;

    public LivraisonService(DataSource ds,
                            CommandeRepository commandeRepo,
                            BonLivraisonRepository blRepo,
                            BonLivraisonLigneRepository blLigneRepo,
                            PrestationRepository prestationRepo,
                            StockService stockService,
                            AuditService audit) {
        this.ds = ds;
        this.commandeRepo = commandeRepo;
        this.blRepo = blRepo;
        this.blLigneRepo = blLigneRepo;
        this.prestationRepo = prestationRepo;
        this.stockService = stockService;
        this.audit = audit;
    }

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
        Set<Integer> idsLignes = new HashSet<>();
        try (Connection conn = ds.getConnection()) {
            for (CommandeLigne l : commandeRepo.findLignesByCommande(conn, commandeId)) {
                idsLignes.add(l.getId());
            }
        } catch (SQLException e) {
            throw new AppException(500, "Erreur SQL lignes de commande");
        }
        return prestationRepo.findAll().stream()
                .filter(p -> idsLignes.contains(p.getCommandeLigneId()))
                .toList();
    }

    public BonLivraison livrer(int commandeId, BonLivraison demande, Integer userId) {
        if (demande == null || demande.getLignes() == null || demande.getLignes().isEmpty())
            throw new AppException(400, "Aucune ligne à livrer");

        BonLivraison saved;
        Commande cmd;

        try (Connection conn = ds.getConnection()) {
            conn.setAutoCommit(false);
            try {
                cmd = commandeLivrable(conn, commandeId);

                String adresse = demande.getAdresseLivraison();
                if (adresse == null || adresse.isBlank()) {
                    adresse = trouverAdresseClient(conn, cmd.getClientId());
                }
                if (adresse == null || adresse.isBlank())
                    throw new AppException(400, "adresseLivraison obligatoire (le client n'a pas d'adresse)");

                BonLivraison bl = new BonLivraison();
                bl.setCommandeId(commandeId);
                bl.setDateLivraison(LocalDate.now());
                bl.setAdresseLivraison(adresse);
                bl.setCreatedAt(LocalDateTime.now());
                bl.setNumero("T" + System.nanoTime());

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
                saved = bl;
                conn.commit();
            } catch (RuntimeException | SQLException e) {
                conn.rollback();
                if (e instanceof AppException ae) throw ae;
                throw new AppException(500, "Erreur SQL lors de la livraison");
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new AppException(500, "Erreur connexion SQL");
        }

        audit.log(userId, "LIVRAISON", "COMMANDE", commandeId,
                "Bon " + saved.getNumero() + " pour commande " + cmd.getNumero());
        return saved;
    }

    public Prestation enregistrerPrestation(int commandeId, Prestation p, Integer userId) {
        if (p == null) throw new AppException(400, "Prestation obligatoire");

        Prestation saved;
        Commande cmd;

        try (Connection conn = ds.getConnection()) {
            conn.setAutoCommit(false);
            try {
                cmd = commandeLivrable(conn, commandeId);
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
                prestationRepo.save(conn, p);
                saved = p;
                conn.commit();
            } catch (RuntimeException | SQLException e) {
                conn.rollback();
                if (e instanceof AppException ae) throw ae;
                throw new AppException(500, "Erreur SQL lors de la prestation");
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new AppException(500, "Erreur connexion SQL");
        }

        audit.log(userId, "PRESTATION", "COMMANDE", commandeId,
                "Prestation sur ligne " + saved.getCommandeLigneId() + " (" + saved.getStatut() + ")");
        return saved;
    }

    private Commande commandeLivrable(Connection conn, int commandeId) throws SQLException {
        Commande cmd = commandeRepo.findById(conn, commandeId)
                .orElseThrow(() -> new AppException(404, "Commande introuvable : " + commandeId));
        if (!ETATS_LIVRABLES.contains(cmd.getEtat()))
            throw new AppException(400, "La commande doit être EN_PREPARATION ou PARTIELLEMENT_LIVREE (état actuel : "
                    + cmd.getEtat() + ")");
        return cmd;
    }

    private CommandeLigne ligneDeLaCommande(Connection conn, Integer ligneId, int commandeId) throws SQLException {
        if (ligneId == null) throw new AppException(400, "commandeLigneId obligatoire");
        String sql = "SELECT * FROM commande_ligne WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, ligneId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new AppException(404, "Ligne de commande introuvable : " + ligneId);
                CommandeLigne l = new CommandeLigne();
                l.setId(rs.getInt("id"));
                l.setCommandeId(rs.getInt("commande_id"));
                l.setProduitId((Integer) rs.getObject("produit_id"));
                l.setServiceId((Integer) rs.getObject("service_id"));
                l.setDesignation(rs.getString("designation"));
                l.setQuantiteCommandee(rs.getInt("quantite_commandee"));
                l.setQuantiteLivree(rs.getInt("quantite_livree"));
                l.setEtat(rs.getString("etat"));
                if (!l.getCommandeId().equals(commandeId))
                    throw new AppException(400, "La ligne " + ligneId + " n'appartient pas à cette commande");
                return l;
            }
        }
    }

    private int quantiteValide(Integer q, CommandeLigne l) {
        if (q == null || q <= 0) throw new AppException(400, "La quantité doit être positive");
        int livree = l.getQuantiteLivree() == null ? 0 : l.getQuantiteLivree();
        int reste = l.getQuantiteCommandee() - livree;
        if (q > reste)
            throw new AppException(400, "Ligne " + l.getId() + " : reste à livrer = " + reste);
        return q;
    }

    private String trouverAdresseClient(Connection conn, int clientId) throws SQLException {
        String sql = "SELECT adresse FROM client WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, clientId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString("adresse") : null;
            }
        }
    }

    private void sortirDuStock(Connection conn, CommandeLigne l, int q, BonLivraison bl) throws SQLException {
        String sql = "SELECT gere_en_stock FROM produit WHERE id = ?";
        boolean gereEnStock;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, l.getProduitId());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new AppException(404, "Produit introuvable : " + l.getProduitId());
                gereEnStock = rs.getBoolean("gere_en_stock");
            }
        }
        if (!gereEnStock) return;

        MouvementStock m = new MouvementStock();
        m.setProduitId(l.getProduitId());
        m.setNature("SORTIE");
        m.setQuantite(q);
        m.setReferenceType("LIVRAISON");
        m.setReferenceId(bl.getId());
        m.setCommentaire(bl.getNumero());
        stockService.enregistrer(conn, m);
    }

    private void avancerLigne(Connection conn, CommandeLigne l, int q) throws SQLException {
        int nouvelleQte = (l.getQuantiteLivree() == null ? 0 : l.getQuantiteLivree()) + q;
        String etat = nouvelleQte == l.getQuantiteCommandee() ? "LIVREE" : "PARTIELLE";
        String sql = "UPDATE commande_ligne SET quantite_livree = ?, etat = ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, nouvelleQte);
            ps.setString(2, etat);
            ps.setInt(3, l.getId());
            ps.executeUpdate();
        }
        l.setQuantiteLivree(nouvelleQte);
        l.setEtat(etat);
    }

    private void majEtatCommande(Connection conn, Commande cmd) throws SQLException {
        List<CommandeLigne> lignes = commandeRepo.findLignesByCommande(conn, cmd.getId());
        boolean tout = !lignes.isEmpty();
        for (CommandeLigne l : lignes) {
            int livree = l.getQuantiteLivree() == null ? 0 : l.getQuantiteLivree();
            if (livree < l.getQuantiteCommandee()) {
                tout = false;
                break;
            }
        }
        cmd.setEtat(tout ? "LIVREE" : "PARTIELLEMENT_LIVREE");
        cmd.setUpdatedAt(LocalDateTime.now());
        commandeRepo.save(conn, cmd);
    }
}