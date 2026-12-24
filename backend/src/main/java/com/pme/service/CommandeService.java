package com.pme.service;

import com.pme.domain.Commande;
import com.pme.domain.CommandeLigne;
import com.pme.domain.Devis;
import com.pme.domain.DevisLigne;
import com.pme.exception.AppException;
import com.pme.repository.CommandeRepository;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class CommandeService {

    private static final Map<String, Set<String>> TRANSITIONS = Map.of(
            "EN_ATTENTE", Set.of("CONFIRMEE", "ANNULEE"),
            "CONFIRMEE", Set.of("EN_PREPARATION", "ANNULEE"),
            "EN_PREPARATION", Set.of("PARTIELLEMENT_LIVREE", "LIVREE", "ANNULEE"),
            "PARTIELLEMENT_LIVREE", Set.of("LIVREE"),
            "LIVREE", Set.of("FACTUREE"),
            "FACTUREE", Set.of(),
            "ANNULEE", Set.of()
    );

    private static final Set<String> ETATS_ACTIFS_EXECUTION = Set.of(
            "EN_PREPARATION", "PARTIELLEMENT_LIVREE"
    );

    private final CommandeRepository repo;
    private final DevisService devisService;
    private final DataSource ds;
    private final AuditService audit;

    public CommandeService(CommandeRepository repo, DevisService devisService, DataSource ds, AuditService audit) {
        this.repo = repo;
        this.devisService = devisService;
        this.ds = ds;
        this.audit = audit;
    }

    public List<Commande> findAll() {
        List<Commande> commandes = repo.findAll();
        try (Connection conn = ds.getConnection()) {
            for (Commande c : commandes) {
                enrichirDisponibiliteActions(conn, c);
            }
        } catch (SQLException e) {
            throw new AppException(500, "Erreur SQL chargement lignes commandes");
        }
        return commandes;
    }

    public Commande findById(int id) {
        Commande c = repo.findById(id)
                .orElseThrow(() -> new AppException(404, "Commande introuvable : " + id));
        try (Connection conn = ds.getConnection()) {
            enrichirDisponibiliteActions(conn, c);
        } catch (SQLException e) {
            throw new AppException(500, "Erreur SQL chargement lignes commande");
        }
        return c;
    }

    private void enrichirDisponibiliteActions(Connection conn, Commande c) throws SQLException {
        boolean etatActif = ETATS_ACTIFS_EXECUTION.contains(c.getEtat());
        if (!etatActif) {
            c.setAProduitsLivrables(false);
            c.setAServicesRestants(false);
            return;
        }

        List<CommandeLigne> lignes = c.getLignes();
        if (lignes == null || lignes.isEmpty()) {
            lignes = repo.findLignesByCommande(conn, c.getId());
        }

        boolean hasProduits = false;
        boolean hasServices = false;

        for (CommandeLigne l : lignes) {
            int livree = l.getQuantiteLivree() == null ? 0 : l.getQuantiteLivree();
            int reste = l.getQuantiteCommandee() - livree;
            if (reste <= 0) continue;

            if (l.getProduitId() != null) hasProduits = true;
            if (l.getServiceId() != null) hasServices = true;
        }

        c.setAProduitsLivrables(hasProduits);
        c.setAServicesRestants(hasServices);
    }

    public Commande creerDepuisDevis(int devisId, Integer userId) {
        Devis d = devisService.findById(devisId);
        if (!"ACCEPTE".equals(d.getEtat()))
            throw new AppException(400, "Le devis doit être ACCEPTE");

        try (Connection conn = ds.getConnection()) {
            if (repo.findByDevis(conn, devisId).isPresent())
                throw new AppException(400, "Devis déjà transformé en commande");
        } catch (SQLException e) {
            throw new AppException(500, "Erreur SQL devis");
        }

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

    public Commande create(Commande c, Integer userId) {
        if (c == null || c.getClientId() == null) throw new AppException(400, "clientId obligatoire");
        if (c.getLignes() == null || c.getLignes().isEmpty()) throw new AppException(400, "Au moins une ligne");
        c.setDevisId(null);
        return enregistrer(c, c.getLignes(), userId);
    }

    public Commande changeEtat(int id, String nouvelEtat, Integer userId) {
        Commande saved;
        try (Connection conn = ds.getConnection()) {
            conn.setAutoCommit(false);
            try {
                Commande c = repo.findById(conn, id)
                        .orElseThrow(() -> new AppException(404, "Commande introuvable : " + id));

                if ("FACTUREE".equals(nouvelEtat))
                    throw new AppException(400, "FACTUREE est automatique");

                Set<String> suivants = TRANSITIONS.get(c.getEtat());
                if (nouvelEtat == null || suivants == null || !suivants.contains(nouvelEtat))
                    throw new AppException(400, "Passage impossible : " + c.getEtat() + " -> " + nouvelEtat);

                c.setEtat(nouvelEtat);
                c.setUpdatedAt(LocalDateTime.now());

                if ("CONFIRMEE".equals(nouvelEtat) || "EN_PREPARATION".equals(nouvelEtat)) {
                    for (CommandeLigne l : c.getLignes()) {
                        l.setEtat(etatStockSql(conn, l));
                        repo.saveLigne(conn, l);
                    }
                }

                saved = repo.save(conn, c);
                enrichirDisponibiliteActions(conn, saved);
                conn.commit();
            } catch (RuntimeException | SQLException e) {
                conn.rollback();
                if (e instanceof AppException ae) throw ae;
                throw new AppException(500, "Erreur SQL changement d'état");
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new AppException(500, "Erreur connexion SQL");
        }

        audit.log(userId, "CHANGE_ETAT", "COMMANDE", id, saved.getNumero() + " -> " + nouvelEtat);
        return saved;
    }

    private Commande enregistrer(Commande c, List<CommandeLigne> lignes, Integer userId) {
        LocalDateTime now = LocalDateTime.now();
        c.setId(null);
        c.setNumero("T" + System.nanoTime());
        c.setDateCommande(LocalDate.now());
        c.setEtat("EN_ATTENTE");
        c.setCreatedAt(now);
        c.setUpdatedAt(now);

        Commande saved;
        try (Connection conn = ds.getConnection()) {
            conn.setAutoCommit(false);
            try {
                if (!repo.existsClient(conn, c.getClientId()))
                    throw new AppException(404, "Client introuvable : " + c.getClientId());

                repo.save(conn, c);
                c.setNumero(String.format("CMD-%03d", c.getId()));

                BigDecimal cent = new BigDecimal("100");
                BigDecimal ht = BigDecimal.ZERO;
                BigDecimal tva = BigDecimal.ZERO;
                List<CommandeLigne> enregistrees = new ArrayList<>();

                for (CommandeLigne l : lignes) {
                    completerLigneSql(conn, l);
                    BigDecimal ligneHt = l.getPrixUnitaire()
                            .multiply(BigDecimal.valueOf(l.getQuantiteCommandee()))
                            .multiply(cent.subtract(l.getRemise()))
                            .divide(cent, 2, RoundingMode.HALF_UP);

                    l.setId(null);
                    l.setCommandeId(c.getId());
                    l.setQuantiteLivree(0);
                    l.setTotalHt(ligneHt);
                    l.setEtat(etatStockSql(conn, l));
                    repo.saveLigne(conn, l);

                    ht = ht.add(ligneHt);
                    tva = tva.add(ligneHt.multiply(l.getTauxTva()).divide(cent, 2, RoundingMode.HALF_UP));
                    enregistrees.add(l);
                }

                c.setTotalHt(ht);
                c.setTotalTva(tva);
                c.setTotalTtc(ht.add(tva));
                c.setLignes(enregistrees);
                saved = repo.save(conn, c);
                enrichirDisponibiliteActions(conn, saved);
                conn.commit();
            } catch (RuntimeException | SQLException e) {
                conn.rollback();
                if (e instanceof AppException ae) throw ae;
                throw new AppException(500, "Erreur SQL enregistrement commande");
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new AppException(500, "Erreur connexion SQL");
        }

        audit.log(userId, "CREATE", "COMMANDE", saved.getId(), "Creation commande " + saved.getNumero());
        return saved;
    }

    private void completerLigneSql(Connection conn, CommandeLigne l) throws SQLException {
        if ((l.getProduitId() == null) == (l.getServiceId() == null))
            throw new AppException(400, "produitId OU serviceId obligatoire");
        if (l.getQuantiteCommandee() == null || l.getQuantiteCommandee() <= 0)
            throw new AppException(400, "Quantité positive obligatoire");

        if (l.getProduitId() != null) {
            String sql = "SELECT nom, prix_vente, taux_tva FROM produit WHERE id = ?";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, l.getProduitId());
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) throw new AppException(404, "Produit introuvable : " + l.getProduitId());
                    if (l.getDesignation() == null || l.getDesignation().isBlank()) l.setDesignation(rs.getString("nom"));
                    if (l.getPrixUnitaire() == null) l.setPrixUnitaire(rs.getBigDecimal("prix_vente"));
                    if (l.getTauxTva() == null) l.setTauxTva(rs.getBigDecimal("taux_tva"));
                }
            }
        } else if (l.getServiceId() != null) {
            String sql = "SELECT designation, tarif, taux_tva, actif FROM service WHERE id = ?";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, l.getServiceId());
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) throw new AppException(404, "Service introuvable : " + l.getServiceId());
                    if (!rs.getBoolean("actif"))
                        throw new AppException(400, "Service désactivé : " + l.getServiceId());
                    if (l.getDesignation() == null || l.getDesignation().isBlank()) l.setDesignation(rs.getString("designation"));
                    if (l.getPrixUnitaire() == null) l.setPrixUnitaire(rs.getBigDecimal("tarif"));
                    if (l.getTauxTva() == null) l.setTauxTva(rs.getBigDecimal("taux_tva"));
                }
            }
        }

        if (l.getDesignation() == null || l.getDesignation().isBlank()) throw new AppException(400, "designation obligatoire");
        if (l.getPrixUnitaire() == null) throw new AppException(400, "prixUnitaire obligatoire");
        if (l.getTauxTva() == null) throw new AppException(400, "tauxTva obligatoire");
        if (l.getRemise() == null) l.setRemise(BigDecimal.ZERO);

        BigDecimal remiseGros = new BigDecimal("10");
        if (l.getQuantiteCommandee() > 20 && l.getRemise().compareTo(remiseGros) < 0) {
            l.setRemise(remiseGros);
        }
    }

    private String etatStockSql(Connection conn, CommandeLigne l) throws SQLException {
        if (l.getProduitId() == null) return "DISPONIBLE";
        String sql = "SELECT gere_en_stock, quantite_stock FROM produit WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, l.getProduitId());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next() || !rs.getBoolean("gere_en_stock")) return "DISPONIBLE";
                int stock = rs.getInt("quantite_stock");
                int livree = l.getQuantiteLivree() == null ? 0 : l.getQuantiteLivree();
                int reste = l.getQuantiteCommandee() - livree;
                if (stock >= reste) return "DISPONIBLE";
                if (stock > 0) return "PARTIELLE";
                return "INDISPONIBLE";
            }
        }
    }
}