package com.pme.service;

import com.pme.domain.Commande;
import com.pme.domain.CommandeLigne;
import com.pme.exception.AppException;
import com.pme.repository.CommandeLigneRepository;
import com.pme.repository.CommandeRepository;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class CommandeLigneService {

    private static final BigDecimal CENT = new BigDecimal("100");

    private final CommandeRepository commandeRepo;
    private final CommandeLigneRepository ligneRepo;
    private final DataSource ds;
    private final AuditService auditService;

    public CommandeLigneService(CommandeRepository commandeRepo,
                                CommandeLigneRepository ligneRepo,
                                DataSource ds,
                                AuditService auditService) {
        this.commandeRepo = commandeRepo;
        this.ligneRepo = ligneRepo;
        this.ds = ds;
        this.auditService = auditService;
    }

    public List<CommandeLigne> findByCommande(int commandeId) {
        commandeRepo.findById(commandeId)
                .orElseThrow(() -> new AppException(404, "Commande introuvable : " + commandeId));
        return ligneRepo.findByCommande(commandeId);
    }

    public Commande ajouter(int commandeId, CommandeLigne data, Integer userId) {
        if (data == null) throw new AppException(400, "Ligne obligatoire");

        try (Connection conn = ds.getConnection()) {
            conn.setAutoCommit(false);
            try {
                Commande c = enAttente(conn, commandeId);
                List<CommandeLigne> lignes = new ArrayList<>(ligneRepo.findByCommande(conn, commandeId));

                data.setId(null);
                data.setCommandeId(commandeId);
                data.setQuantiteLivree(0);
                completerSql(conn, data);
                calculer(data);
                data.setEtat(etatStockSql(conn, data));
                ligneRepo.save(conn, data);

                lignes.add(data);
                recalculer(conn, c, lignes);
                conn.commit();
            } catch (RuntimeException | SQLException e) {
                conn.rollback();
                if (e instanceof AppException ae) throw ae;
                throw new AppException(500, "Erreur SQL ajout ligne");
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new AppException(500, "Erreur connexion SQL");
        }

        audit(userId, "AJOUT_LIGNE", commandeId, "Ligne ajoutee : " + data.getDesignation());
        return charger(commandeId);
    }

    public Commande modifier(int commandeId, int ligneId, CommandeLigne data, Integer userId) {
        if (data == null) throw new AppException(400, "Ligne obligatoire");

        try (Connection conn = ds.getConnection()) {
            conn.setAutoCommit(false);
            try {
                Commande c = enAttente(conn, commandeId);
                CommandeLigne l = trouver(conn, commandeId, ligneId);

                if (data.getDesignation() != null && !data.getDesignation().isBlank()) l.setDesignation(data.getDesignation());
                if (data.getQuantiteCommandee() != null) l.setQuantiteCommandee(data.getQuantiteCommandee());
                if (data.getPrixUnitaire() != null) l.setPrixUnitaire(data.getPrixUnitaire());
                if (data.getRemise() != null) l.setRemise(data.getRemise());
                if (data.getTauxTva() != null) l.setTauxTva(data.getTauxTva());

                completerSql(conn, l);
                calculer(l);
                l.setEtat(etatStockSql(conn, l));
                ligneRepo.save(conn, l);

                List<CommandeLigne> lignes = ligneRepo.findByCommande(conn, commandeId).stream()
                        .map(x -> x.getId().equals(l.getId()) ? l : x)
                        .toList();
                recalculer(conn, c, lignes);
                conn.commit();
            } catch (RuntimeException | SQLException e) {
                conn.rollback();
                if (e instanceof AppException ae) throw ae;
                throw new AppException(500, "Erreur SQL modification ligne");
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new AppException(500, "Erreur connexion SQL");
        }

        audit(userId, "MODIF_LIGNE", commandeId, "Ligne " + ligneId + " modifiee");
        return charger(commandeId);
    }

    public Commande supprimer(int commandeId, int ligneId, Integer userId) {
        try (Connection conn = ds.getConnection()) {
            conn.setAutoCommit(false);
            try {
                Commande c = enAttente(conn, commandeId);
                trouver(conn, commandeId, ligneId);

                List<CommandeLigne> restantes = ligneRepo.findByCommande(conn, commandeId).stream()
                        .filter(x -> !x.getId().equals(ligneId))
                        .toList();
                if (restantes.isEmpty())
                    throw new AppException(400, "Une commande doit garder au moins une ligne");

                ligneRepo.deleteById(conn, ligneId);
                recalculer(conn, c, restantes);
                conn.commit();
            } catch (RuntimeException | SQLException e) {
                conn.rollback();
                if (e instanceof AppException ae) throw ae;
                throw new AppException(500, "Erreur SQL suppression ligne");
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new AppException(500, "Erreur connexion SQL");
        }

        audit(userId, "SUPPR_LIGNE", commandeId, "Ligne " + ligneId + " supprimee");
        return charger(commandeId);
    }

    private Commande enAttente(Connection conn, int commandeId) throws SQLException {
        Commande c = commandeRepo.findById(conn, commandeId)
                .orElseThrow(() -> new AppException(404, "Commande introuvable : " + commandeId));
        if (!"EN_ATTENTE".equals(c.getEtat()))
            throw new AppException(409, "Commande " + c.getEtat() + " : ses lignes ne sont plus modifiables");
        return c;
    }

    private CommandeLigne trouver(Connection conn, int commandeId, int ligneId) throws SQLException {
        return ligneRepo.findById(conn, ligneId)
                .filter(l -> l.getCommandeId() != null && l.getCommandeId() == commandeId)
                .orElseThrow(() -> new AppException(404, "Ligne introuvable : " + ligneId));
    }

    private void completerSql(Connection conn, CommandeLigne l) throws SQLException {
        if ((l.getProduitId() == null) == (l.getServiceId() == null))
            throw new AppException(400, "Une ligne doit avoir un produitId OU un serviceId");
        if (l.getQuantiteCommandee() == null || l.getQuantiteCommandee() <= 0)
            throw new AppException(400, "La quantité doit être positive");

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
        }
        if (l.getDesignation() == null || l.getDesignation().isBlank())
            throw new AppException(400, "designation obligatoire");
        if (l.getPrixUnitaire() == null) throw new AppException(400, "prixUnitaire obligatoire");
        if (l.getTauxTva() == null) throw new AppException(400, "tauxTva obligatoire");
        if (l.getRemise() == null) l.setRemise(BigDecimal.ZERO);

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

    private String etatStockSql(Connection conn, CommandeLigne l) throws SQLException {
        if (l.getProduitId() == null) return "DISPONIBLE";
        String sql = "SELECT gere_en_stock, quantite_stock FROM produit WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, l.getProduitId());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next() || !rs.getBoolean("gere_en_stock")) return "DISPONIBLE";
                int stock = rs.getInt("quantite_stock");
                int reste = l.getQuantiteCommandee() - (l.getQuantiteLivree() == null ? 0 : l.getQuantiteLivree());
                if (stock >= reste) return "DISPONIBLE";
                if (stock > 0) return "PARTIELLE";
                return "INDISPONIBLE";
            }
        }
    }

    private void recalculer(Connection conn, Commande c, List<CommandeLigne> lignes) throws SQLException {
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