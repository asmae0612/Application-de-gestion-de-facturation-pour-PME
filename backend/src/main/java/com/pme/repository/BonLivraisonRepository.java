package com.pme.repository;

import com.pme.domain.BonLivraison;
import com.pme.exception.AppException;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class BonLivraisonRepository {

    private final DataSource ds;

    public BonLivraisonRepository(DataSource ds) {
        this.ds = ds;
    }

    public List<BonLivraison> findByCommande(int commandeId) {
        String sql = """
                SELECT id, numero, commande_id, date_livraison, adresse_livraison, created_at
                FROM bon_livraison
                WHERE commande_id = ?
                ORDER BY id DESC
                """;
        try (Connection conn = ds.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, commandeId);
            List<BonLivraison> list = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapBon(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            throw new AppException(500, "Erreur SQL bons de livraison");
        }
    }

    public Optional<BonLivraison> findById(int id) {
        String sql = """
                SELECT id, numero, commande_id, date_livraison, adresse_livraison, created_at
                FROM bon_livraison
                WHERE id = ?
                """;
        try (Connection conn = ds.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapBon(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new AppException(500, "Erreur SQL bon de livraison " + id);
        }
    }

    public BonLivraison save(BonLivraison bl) {
        try (Connection conn = ds.getConnection()) {
            return save(conn, bl);
        } catch (SQLException e) {
            throw new AppException(500, "Erreur SQL sauvegarde bon de livraison");
        }
    }

    public BonLivraison save(Connection conn, BonLivraison bl) throws SQLException {
        if (bl.getId() == null) {
            if (bl.getCreatedAt() == null) {
                bl.setCreatedAt(LocalDateTime.now());
            }
            String sql = """
                    INSERT INTO bon_livraison (numero, commande_id, date_livraison, adresse_livraison, created_at)
                    VALUES (?, ?, ?, ?, ?)
                    RETURNING id
                    """;
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                bindBon(ps, bl);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        bl.setId(rs.getInt("id"));
                    }
                }
            }
        } else {
            String sql = """
                    UPDATE bon_livraison
                    SET numero = ?, commande_id = ?, date_livraison = ?, adresse_livraison = ?, created_at = ?
                    WHERE id = ?
                    """;
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                bindBon(ps, bl);
                ps.setInt(6, bl.getId());
                ps.executeUpdate();
            }
        }
        return bl;
    }

    private void bindBon(PreparedStatement ps, BonLivraison bl) throws SQLException {
        ps.setString(1, bl.getNumero());
        if (bl.getCommandeId() == null) {
            ps.setNull(2, Types.INTEGER);
        } else {
            ps.setInt(2, bl.getCommandeId());
        }
        ps.setDate(3, bl.getDateLivraison() == null ? null : Date.valueOf(bl.getDateLivraison()));
        ps.setString(4, bl.getAdresseLivraison());
        ps.setTimestamp(5, bl.getCreatedAt() == null ? null : Timestamp.valueOf(bl.getCreatedAt()));
    }

    private BonLivraison mapBon(ResultSet rs) throws SQLException {
        BonLivraison b = new BonLivraison();
        b.setId(rs.getInt("id"));
        b.setNumero(rs.getString("numero"));
        int commandeId = rs.getInt("commande_id");
        b.setCommandeId(rs.wasNull() ? null : commandeId);
        Date d = rs.getDate("date_livraison");
        b.setDateLivraison(d == null ? null : d.toLocalDate());
        b.setAdresseLivraison(rs.getString("adresse_livraison"));
        Timestamp cr = rs.getTimestamp("created_at");
        b.setCreatedAt(cr == null ? null : cr.toLocalDateTime());
        return b;
    }
}