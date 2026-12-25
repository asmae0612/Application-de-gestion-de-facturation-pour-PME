package com.pme.repository;

import com.pme.domain.PaiementFacture;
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

public class PaiementFactureRepository {

    private final DataSource ds;

    public PaiementFactureRepository(DataSource ds) {
        this.ds = ds;
    }

    public List<PaiementFacture> findByFacture(int factureId) {
        String sql = """
                SELECT id, paiement_id, facture_id, montant_alloue, created_at
                FROM paiement_facture
                WHERE facture_id = ?
                ORDER BY id ASC
                """;
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, factureId);
            try (ResultSet rs = ps.executeQuery()) {
                List<PaiementFacture> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(map(rs));
                }
                return list;
            }
        } catch (SQLException e) {
            throw new RepositoryException("SQL findByFacture paiement_facture", e);
        }
    }

    public Optional<PaiementFacture> findById(int id) {
        String sql = """
                SELECT id, paiement_id, facture_id, montant_alloue, created_at
                FROM paiement_facture
                WHERE id = ?
                """;
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new RepositoryException("SQL findById paiement_facture", e);
        }
    }

    public PaiementFacture save(Connection c, PaiementFacture pf) throws SQLException {
        String sql = """
                INSERT INTO paiement_facture (paiement_id, facture_id, montant_alloue, created_at)
                VALUES (?, ?, ?, ?)
                RETURNING id
                """;
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setObject(1, pf.getPaiementId(), Types.INTEGER);
            ps.setObject(2, pf.getFactureId(), Types.INTEGER);
            ps.setBigDecimal(3, pf.getMontantAlloue());
            ps.setTimestamp(4, pf.getCreatedAt() == null ? null : Timestamp.valueOf(pf.getCreatedAt()));
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    pf.setId(rs.getInt("id"));
                }
            }
            return pf;
        }
    }
    public List<PaiementFacture> findAll() {
        String sql = """
                SELECT id, paiement_id, facture_id, montant_alloue, created_at
                FROM paiement_facture
                ORDER BY id DESC
                """;
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<PaiementFacture> list = new ArrayList<>();
            while (rs.next()) {
                list.add(map(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new RepositoryException("SQL findAll paiement_facture", e);
        }
    }

    private PaiementFacture map(ResultSet rs) throws SQLException {
        PaiementFacture pf = new PaiementFacture();
        pf.setId(rs.getInt("id"));
        pf.setPaiementId((Integer) rs.getObject("paiement_id"));
        pf.setFactureId((Integer) rs.getObject("facture_id"));
        pf.setMontantAlloue(rs.getBigDecimal("montant_alloue"));
        Timestamp ts = rs.getTimestamp("created_at");
        pf.setCreatedAt(ts == null ? null : ts.toLocalDateTime());
        return pf;
    }
}