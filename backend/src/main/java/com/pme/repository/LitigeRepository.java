package com.pme.repository;

import com.pme.domain.Litige;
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

public class LitigeRepository {

    private final DataSource ds;

    public LitigeRepository(DataSource ds) {
        this.ds = ds;
    }
    public Optional<Litige> findById(Connection conn, int id) {
        String sql = """
                SELECT id, numero, facture_id, client_id, motif, description, statut, decision,
                       montant_conteste, date_ouverture, date_resolution, ouvert_par, created_at, updated_at
                FROM litige
                WHERE id = ?
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new RepositoryException("SQL findById litige", e);
        }
    }

    public List<Litige> findAll() {
        String sql = """
                SELECT id, numero, facture_id, client_id, motif, description, statut, montant_conteste,
                       date_ouverture, date_resolution, decision, ouvert_par, created_at, updated_at
                FROM litige
                ORDER BY id DESC
                """;
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<Litige> list = new ArrayList<>();
            while (rs.next()) {
                list.add(map(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new RepositoryException("SQL findAll litige", e);
        }
    }

    public Optional<Litige> findById(int id) {
        String sql = """
                SELECT id, numero, facture_id, client_id, motif, description, statut, montant_conteste,
                       date_ouverture, date_resolution, decision, ouvert_par, created_at, updated_at
                FROM litige
                WHERE id = ?
                """;
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new RepositoryException("SQL findById litige", e);
        }
    }

    public List<Litige> findByStatut(String statut) {
        String sql = """
                SELECT id, numero, facture_id, client_id, motif, description, statut, montant_conteste,
                       date_ouverture, date_resolution, decision, ouvert_par, created_at, updated_at
                FROM litige
                WHERE UPPER(statut) = UPPER(?)
                ORDER BY id DESC
                """;
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, statut);
            try (ResultSet rs = ps.executeQuery()) {
                List<Litige> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(map(rs));
                }
                return list;
            }
        } catch (SQLException e) {
            throw new RepositoryException("SQL findByStatut litige", e);
        }
    }

    public List<Litige> findByClient(int clientId) {
        String sql = """
                SELECT id, numero, facture_id, client_id, motif, description, statut, montant_conteste,
                       date_ouverture, date_resolution, decision, ouvert_par, created_at, updated_at
                FROM litige
                WHERE client_id = ?
                ORDER BY id DESC
                """;
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, clientId);
            try (ResultSet rs = ps.executeQuery()) {
                List<Litige> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(map(rs));
                }
                return list;
            }
        } catch (SQLException e) {
            throw new RepositoryException("SQL findByClient litige", e);
        }
    }

    public boolean existeOuvertPourFacture(int factureId) {
        String sql = """
                SELECT 1 FROM litige
                WHERE facture_id = ? AND COALESCE(statut, '') NOT IN ('RESOLU', 'CLOS')
                LIMIT 1
                """;
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, factureId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new RepositoryException("SQL existeOuvertPourFacture litige", e);
        }
    }

    public boolean clientBloque(int clientId) {
        String sql = """
                SELECT 1 FROM litige
                WHERE client_id = ? AND decision = 'CLIENT_BLOQUE' AND COALESCE(statut, '') <> 'CLOS'
                LIMIT 1
                """;
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, clientId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new RepositoryException("SQL clientBloque litige", e);
        }
    }

    public Litige save(Connection c, Litige l) throws SQLException {
        if (l.getId() == null) {
            String sql = """
                    INSERT INTO litige (numero, facture_id, client_id, motif, description, statut, montant_conteste,
                                        date_ouverture, date_resolution, decision, ouvert_par, created_at, updated_at)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                    RETURNING id
                    """;
            try (PreparedStatement ps = c.prepareStatement(sql)) {
                bind(ps, l);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        l.setId(rs.getInt("id"));
                    }
                }
            }
        } else {
            String sql = """
                    UPDATE litige
                    SET numero = ?, facture_id = ?, client_id = ?, motif = ?, description = ?, statut = ?,
                        montant_conteste = ?, date_ouverture = ?, date_resolution = ?, decision = ?,
                        ouvert_par = ?, created_at = ?, updated_at = ?
                    WHERE id = ?
                    """;
            try (PreparedStatement ps = c.prepareStatement(sql)) {
                bind(ps, l);
                ps.setInt(14, l.getId());
                ps.executeUpdate();
            }
        }
        return l;
    }

    private void bind(PreparedStatement ps, Litige l) throws SQLException {
        ps.setString(1, l.getNumero());
        ps.setObject(2, l.getFactureId(), Types.INTEGER);
        ps.setObject(3, l.getClientId(), Types.INTEGER);
        ps.setString(4, l.getMotif());
        ps.setString(5, l.getDescription());
        ps.setString(6, l.getStatut());
        ps.setBigDecimal(7, l.getMontantConteste());
        ps.setDate(8, l.getDateOuverture() == null ? null : Date.valueOf(l.getDateOuverture()));
        ps.setDate(9, l.getDateResolution() == null ? null : Date.valueOf(l.getDateResolution()));
        ps.setString(10, l.getDecision());
        ps.setObject(11, l.getOuvertPar(), Types.INTEGER);
        ps.setTimestamp(12, l.getCreatedAt() == null ? null : Timestamp.valueOf(l.getCreatedAt()));
        ps.setTimestamp(13, l.getUpdatedAt() == null ? null : Timestamp.valueOf(l.getUpdatedAt()));
    }

    private Litige map(ResultSet rs) throws SQLException {
        Litige l = new Litige();
        l.setId(rs.getInt("id"));
        l.setNumero(rs.getString("numero"));
        l.setFactureId((Integer) rs.getObject("facture_id"));
        l.setClientId((Integer) rs.getObject("client_id"));
        l.setMotif(rs.getString("motif"));
        l.setDescription(rs.getString("description"));
        l.setStatut(rs.getString("statut"));
        l.setMontantConteste(rs.getBigDecimal("montant_conteste"));
        Date dOuv = rs.getDate("date_ouverture");
        l.setDateOuverture(dOuv == null ? null : dOuv.toLocalDate());
        Date dRes = rs.getDate("date_resolution");
        l.setDateResolution(dRes == null ? null : dRes.toLocalDate());
        l.setDecision(rs.getString("decision"));
        l.setOuvertPar((Integer) rs.getObject("ouvert_par"));
        Timestamp cr = rs.getTimestamp("created_at");
        l.setCreatedAt(cr == null ? null : cr.toLocalDateTime());
        Timestamp up = rs.getTimestamp("updated_at");
        l.setUpdatedAt(up == null ? null : up.toLocalDateTime());
        return l;
    }
}