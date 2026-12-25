package com.pme.repository;

import com.pme.domain.LitigeHistorique;
import com.pme.exception.RepositoryException;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class LitigeHistoriqueRepository {

    private final DataSource ds;

    public LitigeHistoriqueRepository(DataSource ds) {
        this.ds = ds;
    }

    public List<LitigeHistorique> findByLitige(int litigeId) {
        String sql = """
                SELECT id, litige_id, date_action, auteur_id, ancien_statut, nouveau_statut, decision, commentaire
                FROM litige_historique
                WHERE litige_id = ?
                ORDER BY id
                """;
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, litigeId);
            try (ResultSet rs = ps.executeQuery()) {
                List<LitigeHistorique> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(map(rs));
                }
                return list;
            }
        } catch (SQLException e) {
            throw new RepositoryException("SQL findByLitige litige_historique", e);
        }
    }

    public Optional<LitigeHistorique> findById(int id) {
        String sql = """
                SELECT id, litige_id, date_action, auteur_id, ancien_statut, nouveau_statut, decision, commentaire
                FROM litige_historique
                WHERE id = ?
                """;
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new RepositoryException("SQL findById litige_historique", e);
        }
    }

    public LitigeHistorique save(Connection c, LitigeHistorique h) throws SQLException {
        String sql = """
                INSERT INTO litige_historique (litige_id, date_action, auteur_id, ancien_statut, nouveau_statut, decision, commentaire)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                RETURNING id
                """;
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setObject(1, h.getLitigeId(), Types.INTEGER);
            ps.setTimestamp(2, h.getDateAction() == null ? null : Timestamp.valueOf(h.getDateAction()));
            ps.setObject(3, h.getAuteurId(), Types.INTEGER);
            ps.setString(4, h.getAncienStatut());
            ps.setString(5, h.getNouveauStatut());
            ps.setString(6, h.getDecision());
            ps.setString(7, h.getCommentaire());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    h.setId(rs.getInt("id"));
                }
            }
            return h;
        }
    }

    private LitigeHistorique map(ResultSet rs) throws SQLException {
        LitigeHistorique h = new LitigeHistorique();
        h.setId(rs.getInt("id"));
        h.setLitigeId((Integer) rs.getObject("litige_id"));
        Timestamp ts = rs.getTimestamp("date_action");
        h.setDateAction(ts == null ? null : ts.toLocalDateTime());
        h.setAuteurId((Integer) rs.getObject("auteur_id"));
        h.setAncienStatut(rs.getString("ancien_statut"));
        h.setNouveauStatut(rs.getString("nouveau_statut"));
        h.setDecision(rs.getString("decision"));
        h.setCommentaire(rs.getString("commentaire"));
        return h;
    }
}