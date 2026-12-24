package com.pme.repository;

import com.pme.domain.Devis;
import com.pme.exception.AppException;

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

public class DevisRepository {

    private final DataSource ds;

    public DevisRepository(DataSource ds) {
        this.ds = ds;
    }

    public List<Devis> findAll() {
        String sql = "SELECT * FROM devis ORDER BY id DESC";
        try (Connection conn = ds.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<Devis> list = new ArrayList<>();
            while (rs.next()) {
                list.add(mapDevis(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new AppException(500, "Erreur SQL devis");
        }
    }

    public Optional<Devis> findById(int id) {
        try (Connection conn = ds.getConnection()) {
            return findById(conn, id);
        } catch (SQLException e) {
            throw new AppException(500, "Erreur SQL devis " + id);
        }
    }

    public Optional<Devis> findById(Connection conn, int id) throws SQLException {
        String sql = "SELECT * FROM devis WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapDevis(rs)) : Optional.empty();
            }
        }
    }

    public List<Devis> findByClient(int clientId) {
        String sql = "SELECT * FROM devis WHERE client_id = ? ORDER BY date_etablissement DESC, id DESC";
        try (Connection conn = ds.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, clientId);
            try (ResultSet rs = ps.executeQuery()) {
                List<Devis> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(mapDevis(rs));
                }
                return list;
            }
        } catch (SQLException e) {
            throw new AppException(500, "Erreur SQL devis client " + clientId);
        }
    }

    public Optional<Devis> findByNumero(String numero) {
        if (numero == null || numero.isBlank()) {
            return Optional.empty();
        }
        String sql = "SELECT * FROM devis WHERE UPPER(numero) = UPPER(?) LIMIT 1";
        try (Connection conn = ds.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, numero.trim());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapDevis(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new AppException(500, "Erreur SQL devis numero");
        }
    }

    public List<Devis> findByEtat(String etat) {
        if (etat == null || etat.isBlank()) {
            return List.of();
        }
        String sql = "SELECT * FROM devis WHERE UPPER(etat) = UPPER(?) ORDER BY id DESC";
        try (Connection conn = ds.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, etat.trim());
            try (ResultSet rs = ps.executeQuery()) {
                List<Devis> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(mapDevis(rs));
                }
                return list;
            }
        } catch (SQLException e) {
            throw new AppException(500, "Erreur SQL devis etat");
        }
    }

    public Devis save(Devis d) {
        try (Connection conn = ds.getConnection()) {
            return save(conn, d);
        } catch (SQLException e) {
            throw new AppException(500, "Erreur SQL sauvegarde devis");
        }
    }

    public Devis save(Connection conn, Devis d) throws SQLException {
        if (d.getId() == null) {
            String sql = """
                    INSERT INTO devis (numero, client_id, date_etablissement, date_validite, etat,
                        version_courante, total_ht, total_tva, total_ttc, notes, created_at, updated_at)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) RETURNING id
                    """;
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                bindDevis(ps, d);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        d.setId(rs.getInt("id"));
                    }
                }
            }
        } else {
            String sql = """
                    UPDATE devis SET numero=?, client_id=?, date_etablissement=?, date_validite=?, etat=?,
                        version_courante=?, total_ht=?, total_tva=?, total_ttc=?, notes=?, created_at=?, updated_at=?
                    WHERE id=?
                    """;
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                bindDevis(ps, d);
                ps.setInt(13, d.getId());
                ps.executeUpdate();
            }
        }
        return d;
    }

    private void bindDevis(PreparedStatement ps, Devis d) throws SQLException {
        ps.setString(1, d.getNumero());
        ps.setObject(2, d.getClientId(), Types.INTEGER);
        ps.setDate(3, d.getDateEtablissement() == null ? null : Date.valueOf(d.getDateEtablissement()));
        ps.setDate(4, d.getDateValidite() == null ? null : Date.valueOf(d.getDateValidite()));
        ps.setString(5, d.getEtat());
        ps.setObject(6, d.getVersionCourante(), Types.INTEGER);
        ps.setBigDecimal(7, d.getTotalHt());
        ps.setBigDecimal(8, d.getTotalTva());
        ps.setBigDecimal(9, d.getTotalTtc());
        ps.setString(10, d.getNotes());
        ps.setTimestamp(11, d.getCreatedAt() == null ? null : Timestamp.valueOf(d.getCreatedAt()));
        ps.setTimestamp(12, d.getUpdatedAt() == null ? null : Timestamp.valueOf(d.getUpdatedAt()));
    }

    private Devis mapDevis(ResultSet rs) throws SQLException {
        Devis d = new Devis();
        d.setId(rs.getInt("id"));
        d.setNumero(rs.getString("numero"));
        d.setClientId((Integer) rs.getObject("client_id"));
        Date et = rs.getDate("date_etablissement");
        d.setDateEtablissement(et == null ? null : et.toLocalDate());
        Date va = rs.getDate("date_validite");
        d.setDateValidite(va == null ? null : va.toLocalDate());
        d.setEtat(rs.getString("etat"));
        d.setVersionCourante((Integer) rs.getObject("version_courante"));
        d.setTotalHt(rs.getBigDecimal("total_ht"));
        d.setTotalTva(rs.getBigDecimal("total_tva"));
        d.setTotalTtc(rs.getBigDecimal("total_ttc"));
        d.setNotes(rs.getString("notes"));
        Timestamp cr = rs.getTimestamp("created_at");
        d.setCreatedAt(cr == null ? null : cr.toLocalDateTime());
        Timestamp up = rs.getTimestamp("updated_at");
        d.setUpdatedAt(up == null ? null : up.toLocalDateTime());
        return d;
    }
}