package com.pme.service;

import com.pme.domain.Prestation;
import com.pme.exception.AppException;
import com.pme.repository.PrestationRepository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class PrestationService {

    private final DataSource ds;
    private final PrestationRepository prestationRepo;
    private final AuditService auditService;

    public PrestationService(DataSource ds, AuditService auditService) {
        this.ds = ds;
        this.prestationRepo = new PrestationRepository(ds);
        this.auditService = auditService;
    }

    public List<Prestation> findByCommande(int commandeId) {
        try {
            return prestationRepo.findByCommande(commandeId);
        } catch (SQLException e) {
            throw new AppException(500, "Erreur SQL lecture prestations");
        }
    }

    public Map<String, Object> enregistrer(int commandeId,
                                           int commandeLigneId,
                                           Integer quantite,
                                           LocalDate datePrestation,
                                           String description,
                                           Integer userId) {
        if (quantite == null || quantite <= 0) {
            throw new AppException(400, "La quantité de prestation doit être positive");
        }

        try (Connection conn = ds.getConnection()) {
            conn.setAutoCommit(false);
            try {
                int serviceId;
                int commandee;
                int livree;
                String designation;

                String selectSql = """
                        SELECT service_id, designation, quantite_commandee, COALESCE(quantite_livree, 0) AS quantite_livree
                        FROM commande_ligne
                        WHERE id = ? AND commande_id = ?
                        """;
                try (PreparedStatement ps = conn.prepareStatement(selectSql)) {
                    ps.setInt(1, commandeLigneId);
                    ps.setInt(2, commandeId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new AppException(404, "Ligne de commande introuvable : " + commandeLigneId);
                        }
                        serviceId = rs.getInt("service_id");
                        if (rs.wasNull()) {
                            throw new AppException(400, "Cette ligne n'est pas un service, utilisez la livraison");
                        }
                        designation = rs.getString("designation");
                        commandee = rs.getInt("quantite_commandee");
                        livree = rs.getInt("quantite_livree");
                    }
                }

                int reste = commandee - livree;
                if (quantite > reste) {
                    throw new AppException(400, "Quantité supérieure au reste à réaliser (" + reste + ")");
                }

                LocalDate dateEff = datePrestation != null ? datePrestation : LocalDate.now();
                String descEff = (description != null && !description.isBlank())
                        ? description.trim()
                        : designation;

                Prestation p = new Prestation();
                p.setCommandeLigneId(commandeLigneId);
                p.setDatePrestation(dateEff);
                p.setQuantite(quantite);
                p.setDescription(descEff);
                p.setCreatedAt(LocalDateTime.now());

                prestationRepo.save(conn, p);

                int nouvelleLivree = livree + quantite;
                String etatLigne = nouvelleLivree >= commandee ? "LIVREE" : "PARTIELLE";
                try (PreparedStatement ps = conn.prepareStatement(
                        "UPDATE commande_ligne SET quantite_livree = ?, etat = ? WHERE id = ?")) {
                    ps.setInt(1, nouvelleLivree);
                    ps.setString(2, etatLigne);
                    ps.setInt(3, commandeLigneId);
                    ps.executeUpdate();
                }

                String nouvelEtat = recalculerEtatCommande(conn, commandeId);
                String statutPrestation = nouvelleLivree >= commandee
                        ? "REALISEE_TOTALEMENT"
                        : "REALISEE_PARTIELLEMENT";

                conn.commit();

                if (auditService != null) {
                    auditService.log(
                            userId,
                            "PRESTATION",
                            "COMMANDE",
                            commandeId,
                            "Prestation #" + p.getId() + " (" + quantite + " x " + designation + ", service #" + serviceId + ")"
                    );
                }

                Map<String, Object> res = new LinkedHashMap<>();
                res.put("id", p.getId());
                res.put("commandeId", commandeId);
                res.put("commandeLigneId", commandeLigneId);
                res.put("datePrestation", dateEff.toString());
                res.put("quantite", quantite);
                res.put("description", descEff);
                res.put("quantiteLivree", nouvelleLivree);
                res.put("etatCommande", nouvelEtat);
                res.put("statut", statutPrestation);
                return res;
            } catch (RuntimeException | SQLException e) {
                conn.rollback();
                if (e instanceof AppException ae) throw ae;
                throw new AppException(500, "Erreur SQL enregistrement prestation");
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new AppException(500, "Erreur connexion SQL");
        }
    }

    private String recalculerEtatCommande(Connection conn, int commandeId) throws SQLException {
        String sql = """
                SELECT
                    COUNT(*) AS total_lignes,
                    SUM(CASE WHEN COALESCE(quantite_livree, 0) >= quantite_commandee THEN 1 ELSE 0 END) AS lignes_completes,
                    SUM(CASE WHEN COALESCE(quantite_livree, 0) > 0 THEN 1 ELSE 0 END) AS lignes_entamees
                FROM commande_ligne
                WHERE commande_id = ?
                """;
        int total = 0;
        int completes = 0;
        int entamees = 0;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, commandeId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    total = rs.getInt("total_lignes");
                    completes = rs.getInt("lignes_completes");
                    entamees = rs.getInt("lignes_entamees");
                }
            }
        }

        String etat = (total > 0 && completes == total)
                ? "LIVREE"
                : (entamees > 0 ? "PARTIELLEMENT_LIVREE" : "EN_PREPARATION");

        try (PreparedStatement ps = conn.prepareStatement(
                "UPDATE commande SET etat = ?, updated_at = ? WHERE id = ?")) {
            ps.setString(1, etat);
            ps.setTimestamp(2, Timestamp.valueOf(LocalDateTime.now()));
            ps.setInt(3, commandeId);
            ps.executeUpdate();
        }
        return etat;
    }
}