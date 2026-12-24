package com.pme.repository;

import com.pme.domain.Prestation;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class PrestationRepository {

    private final DataSource ds;

    public PrestationRepository(DataSource ds) {
        this.ds = ds;
    }

    public List<Prestation> findAll() throws SQLException {
        String sql = """
                SELECT id, commande_ligne_id, date_prestation, quantite, description, created_at
                FROM prestation
                ORDER BY date_prestation DESC, id DESC
                """;
        List<Prestation> list = new ArrayList<>();
        try (Connection conn = ds.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        }
        return list;
    }

    public List<Prestation> findByCommande(int commandeId) throws SQLException {
        String sql = """
                SELECT p.id, p.commande_ligne_id, p.date_prestation, p.quantite, p.description, p.created_at
                FROM prestation p
                JOIN commande_ligne cl ON cl.id = p.commande_ligne_id
                WHERE cl.commande_id = ?
                ORDER BY p.date_prestation DESC, p.id DESC
                """;
        List<Prestation> list = new ArrayList<>();
        try (Connection conn = ds.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, commandeId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    public List<Prestation> findByCommandeLigneIds(List<Integer> ligneIds) throws SQLException {
        if (ligneIds == null || ligneIds.isEmpty()) {
            return List.of();
        }
        String placeholders = String.join(",", ligneIds.stream().map(id -> "?").toList());
        String sql = """
                SELECT id, commande_ligne_id, date_prestation, quantite, description, created_at
                FROM prestation
                WHERE commande_ligne_id IN (%s)
                ORDER BY date_prestation DESC, id DESC
                """.formatted(placeholders);

        List<Prestation> list = new ArrayList<>();
        try (Connection conn = ds.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 0; i < ligneIds.size(); i++) {
                ps.setInt(i + 1, ligneIds.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    public Optional<Prestation> findById(Connection conn, int id) throws SQLException {
        String sql = """
                SELECT id, commande_ligne_id, date_prestation, quantite, description, created_at
                FROM prestation
                WHERE id = ?
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return Optional.empty();
                return Optional.of(mapRow(rs));
            }
        }
    }

    public Prestation save(Connection conn, Prestation p) throws SQLException {
        if (p.getId() == null) {
            String sql = """
                    INSERT INTO prestation (commande_ligne_id, date_prestation, quantite, description, created_at)
                    VALUES (?, ?, ?, ?, ?)
                    RETURNING id
                    """;
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, p.getCommandeLigneId());
                ps.setDate(2, Date.valueOf(p.getDatePrestation()));
                ps.setInt(3, p.getQuantite());
                ps.setString(4, p.getDescription());
                ps.setTimestamp(5, Timestamp.valueOf(p.getCreatedAt()));
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        p.setId(rs.getInt("id"));
                    }
                }
            }
        } else {
            String sql = """
                    UPDATE prestation
                    SET commande_ligne_id = ?, date_prestation = ?, quantite = ?, description = ?
                    WHERE id = ?
                    """;
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, p.getCommandeLigneId());
                ps.setDate(2, Date.valueOf(p.getDatePrestation()));
                ps.setInt(3, p.getQuantite());
                ps.setString(4, p.getDescription());
                ps.setInt(5, p.getId());
                ps.executeUpdate();
            }
        }
        return p;
    }

    private Prestation mapRow(ResultSet rs) throws SQLException {
        Prestation p = new Prestation();
        p.setId(rs.getInt("id"));
        p.setCommandeLigneId(rs.getInt("commande_ligne_id"));
        Date d = rs.getDate("date_prestation");
        if (d != null) p.setDatePrestation(d.toLocalDate());
        p.setQuantite(rs.getInt("quantite"));
        p.setDescription(rs.getString("description"));
        Timestamp ts = rs.getTimestamp("created_at");
        if (ts != null) p.setCreatedAt(ts.toLocalDateTime());
        return p;
    }
}