package com.pme.repository;

import com.pme.domain.Relance;
import com.pme.exception.RepositoryException;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class RelanceRepository {

    private final DataSource ds;

    public RelanceRepository(DataSource ds) {
        this.ds = ds;
    }

    public List<Relance> findAll() {
        String sql = """
                SELECT id, facture_id, niveau, date_relance, canal, statut, commentaire, created_at
                FROM relance
                ORDER BY id DESC
                """;
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<Relance> list = new ArrayList<>();
            while (rs.next()) {
                list.add(map(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new RepositoryException("SQL findAll relance", e);
        }
    }

    public Optional<Relance> findById(int id) {
        try (Connection c = ds.getConnection()) {
            return findById(c, id);
        } catch (SQLException e) {
            throw new RepositoryException("SQL findById relance", e);
        }
    }

    public Optional<Relance> findById(Connection c, int id) throws SQLException {
        String sql = """
                SELECT id, facture_id, niveau, date_relance, canal, statut, commentaire, created_at
                FROM relance
                WHERE id = ?
                """;
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        }
    }

    public List<Relance> findByFacture(int factureId) {
        String sql = """
                SELECT id, facture_id, niveau, date_relance, canal, statut, commentaire, created_at
                FROM relance
                WHERE facture_id = ?
                ORDER BY niveau ASC, id ASC
                """;
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, factureId);
            try (ResultSet rs = ps.executeQuery()) {
                List<Relance> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(map(rs));
                }
                return list;
            }
        } catch (SQLException e) {
            throw new RepositoryException("SQL findByFacture relance", e);
        }
    }

    public Relance save(Relance r) {
        try (Connection c = ds.getConnection()) {
            return save(c, r);
        } catch (SQLException e) {
            throw new RepositoryException("SQL save relance", e);
        }
    }

    public Relance save(Connection c, Relance r) throws SQLException {
        if (r.getId() == null) {
            String sql = """
                    INSERT INTO relance (facture_id, niveau, date_relance, canal, statut, commentaire, created_at)
                    VALUES (?, ?, ?, ?, ?, ?, ?)
                    RETURNING id
                    """;
            try (PreparedStatement ps = c.prepareStatement(sql)) {
                bind(ps, r);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        r.setId(rs.getInt("id"));
                    }
                }
            }
        } else {
            String sql = """
                    UPDATE relance
                    SET facture_id = ?, niveau = ?, date_relance = ?, canal = ?,
                        statut = ?, commentaire = ?, created_at = ?
                    WHERE id = ?
                    """;
            try (PreparedStatement ps = c.prepareStatement(sql)) {
                bind(ps, r);
                ps.setInt(8, r.getId());
                ps.executeUpdate();
            }
        }
        return r;
    }

    public boolean deleteById(int id) {
        String sql = "DELETE FROM relance WHERE id = ?";
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RepositoryException("SQL deleteById relance", e);
        }
    }

    private void bind(PreparedStatement ps, Relance r) throws SQLException {
        ps.setObject(1, r.getFactureId(), Types.INTEGER);
        ps.setObject(2, r.getNiveau(), Types.INTEGER);
        ps.setDate(3, r.getDateRelance() == null ? null : Date.valueOf(r.getDateRelance()));
        ps.setString(4, r.getCanal());
        ps.setString(5, r.getStatut());
        ps.setString(6, r.getCommentaire());
        ps.setTimestamp(7, r.getCreatedAt() == null ? null : Timestamp.valueOf(r.getCreatedAt()));
    }

    private Relance map(ResultSet rs) throws SQLException {
        Relance r = new Relance();
        r.setId(rs.getInt("id"));
        r.setFactureId((Integer) rs.getObject("facture_id"));
        r.setNiveau((Integer) rs.getObject("niveau"));
        Date d = rs.getDate("date_relance");
        r.setDateRelance(d == null ? null : d.toLocalDate());
        r.setCanal(rs.getString("canal"));
        r.setStatut(rs.getString("statut"));
        r.setCommentaire(rs.getString("commentaire"));
        Timestamp ts = rs.getTimestamp("created_at");
        r.setCreatedAt(ts == null ? null : ts.toLocalDateTime());
        return r;
    }
}