package com.pme.repository;

import com.pme.domain.Paiement;
import com.pme.exception.AppException;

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

public class PaiementRepository {

    private final DataSource ds;

    public PaiementRepository(DataSource ds) {
        this.ds = ds;
    }

    public List<Paiement> findAll() {
        String sql = "SELECT * FROM paiement ORDER BY id DESC";
        try (Connection conn = ds.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<Paiement> list = new ArrayList<>();
            while (rs.next()) list.add(mapPaiement(rs));
            return list;
        } catch (SQLException e) {
            throw new AppException(500, "Erreur SQL paiements");
        }
    }

    public Optional<Paiement> findById(int id) {
        try (Connection conn = ds.getConnection()) {
            return findById(conn, id);
        } catch (SQLException e) {
            throw new AppException(500, "Erreur SQL paiement " + id);
        }
    }

    public Optional<Paiement> findById(Connection conn, int id) throws SQLException {
        String sql = "SELECT * FROM paiement WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapPaiement(rs)) : Optional.empty();
            }
        }
    }

    public Paiement save(Connection conn, Paiement p) throws SQLException {
        if (p.getId() == null) {
            String sql = """
                    INSERT INTO paiement (reference, client_id, date_paiement, mode_paiement, montant, notes, created_at)
                    VALUES (?, ?, ?, ?, ?, ?, ?) RETURNING id
                    """;
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                bindPaiement(ps, p);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) p.setId(rs.getInt("id"));
                }
            }
        } else {
            String sql = """
                    UPDATE paiement
                    SET reference = ?, client_id = ?, date_paiement = ?, mode_paiement = ?,
                        montant = ?, notes = ?, created_at = ?
                    WHERE id = ?
                    """;
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                bindPaiement(ps, p);
                ps.setInt(8, p.getId());
                ps.executeUpdate();
            }
        }
        return p;
    }

    private void bindPaiement(PreparedStatement ps, Paiement p) throws SQLException {
        ps.setString(1, p.getReference());
        ps.setInt(2, p.getClientId());
        ps.setDate(3, p.getDatePaiement() == null ? null : Date.valueOf(p.getDatePaiement()));
        ps.setString(4, p.getModePaiement());
        ps.setBigDecimal(5, p.getMontant());
        ps.setString(6, p.getNotes());
        ps.setTimestamp(7, p.getCreatedAt() == null ? null : Timestamp.valueOf(p.getCreatedAt()));
    }

    private Paiement mapPaiement(ResultSet rs) throws SQLException {
        Paiement p = new Paiement();
        p.setId(rs.getInt("id"));
        p.setReference(rs.getString("reference"));
        p.setClientId(rs.getInt("client_id"));
        Date d = rs.getDate("date_paiement");
        p.setDatePaiement(d == null ? null : d.toLocalDate());
        p.setModePaiement(rs.getString("mode_paiement"));
        p.setMontant(rs.getBigDecimal("montant"));
        p.setNotes(rs.getString("notes"));
        Timestamp cr = rs.getTimestamp("created_at");
        p.setCreatedAt(cr == null ? null : cr.toLocalDateTime());
        return p;
    }
}