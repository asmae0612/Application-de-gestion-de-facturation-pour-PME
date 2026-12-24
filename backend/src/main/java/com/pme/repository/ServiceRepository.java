package com.pme.repository;

import com.pme.domain.Service;
import com.pme.exception.AppException;

import javax.sql.DataSource;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class ServiceRepository {

    private static final String SELECT_WITH_CATEGORIE = """
            SELECT s.id, s.code, s.designation, s.description, s.categorie_id,
                   c.nom AS categorie_nom,
                   s.tarif, s.modalite_facturation, s.taux_tva, s.actif,
                   s.created_at, s.updated_at
            FROM service s
            LEFT JOIN categorie c ON c.id = s.categorie_id
            """;

    private final DataSource ds;

    public ServiceRepository(DataSource ds) {
        this.ds = ds;
    }

    public List<Service> findAll() {
        String sql = SELECT_WITH_CATEGORIE + " ORDER BY s.id DESC";
        List<Service> list = new ArrayList<>();
        try (Connection conn = ds.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new AppException(500, "Erreur SQL lecture services");
        }
    }

    public Optional<Service> findById(int id) {
        try (Connection conn = ds.getConnection()) {
            return findById(conn, id);
        } catch (SQLException e) {
            throw new AppException(500, "Erreur SQL lecture service");
        }
    }

    public Optional<Service> findById(Connection conn, int id) throws SQLException {
        String sql = SELECT_WITH_CATEGORIE + " WHERE s.id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return Optional.empty();
                return Optional.of(mapRow(rs));
            }
        }
    }

    public Service save(Connection conn, Service s) throws SQLException {
        if (s.getId() == null) {
            String sql = """
                    INSERT INTO service (code, designation, description, categorie_id, tarif,
                                         modalite_facturation, taux_tva, actif, created_at, updated_at)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                    RETURNING id
                    """;
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, s.getCode());
                ps.setString(2, s.getDesignation());
                ps.setString(3, s.getDescription());
                if (s.getCategorieId() != null) ps.setInt(4, s.getCategorieId());
                else ps.setNull(4, Types.INTEGER);
                ps.setBigDecimal(5, s.getTarif());
                ps.setString(6, s.getModaliteFacturation());
                ps.setBigDecimal(7, s.getTauxTva());
                ps.setBoolean(8, Boolean.TRUE.equals(s.getActif()));
                ps.setTimestamp(9, Timestamp.valueOf(s.getCreatedAt()));
                ps.setTimestamp(10, Timestamp.valueOf(s.getUpdatedAt()));
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) s.setId(rs.getInt("id"));
                }
            }
            return findById(conn, s.getId()).orElse(s);
        }

        String sql = """
                UPDATE service
                SET code = ?, designation = ?, description = ?, categorie_id = ?, tarif = ?,
                    modalite_facturation = ?, taux_tva = ?, actif = ?, updated_at = ?
                WHERE id = ?
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, s.getCode());
            ps.setString(2, s.getDesignation());
            ps.setString(3, s.getDescription());
            if (s.getCategorieId() != null) ps.setInt(4, s.getCategorieId());
            else ps.setNull(4, Types.INTEGER);
            ps.setBigDecimal(5, s.getTarif());
            ps.setString(6, s.getModaliteFacturation());
            ps.setBigDecimal(7, s.getTauxTva());
            ps.setBoolean(8, Boolean.TRUE.equals(s.getActif()));
            ps.setTimestamp(9, Timestamp.valueOf(s.getUpdatedAt()));
            ps.setInt(10, s.getId());
            ps.executeUpdate();
        }
        return findById(conn, s.getId()).orElse(s);
    }

    public boolean estCommande(int id) {
        String sql = "SELECT EXISTS (SELECT 1 FROM commande_ligne WHERE service_id = ?)";
        try (Connection conn = ds.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getBoolean(1);
            }
        } catch (SQLException e) {
            throw new AppException(500, "Erreur SQL verification commande service");
        }
    }

    public boolean deleteById(int id) {
        String sql = "DELETE FROM service WHERE id = ?";
        try (Connection conn = ds.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            if ("23503".equals(e.getSQLState())) {
                throw new AppException(409, "Ce service est référencé dans d'autres documents (devis, facture...). Désactivez-le au lieu de le supprimer.");
            }
            throw new AppException(500, "Erreur SQL suppression service");
        }
    }

    private Service mapRow(ResultSet rs) throws SQLException {
        Service s = new Service();
        s.setId(rs.getInt("id"));
        s.setCode(rs.getString("code"));
        s.setDesignation(rs.getString("designation"));
        s.setDescription(rs.getString("description"));
        int catId = rs.getInt("categorie_id");
        s.setCategorieId(rs.wasNull() ? null : catId);
        s.setCategorieNom(rs.getString("categorie_nom"));
        s.setTarif(rs.getBigDecimal("tarif"));
        s.setModaliteFacturation(rs.getString("modalite_facturation"));
        s.setTauxTva(rs.getBigDecimal("taux_tva"));
        s.setActif(rs.getBoolean("actif"));
        Timestamp c = rs.getTimestamp("created_at");
        Timestamp u = rs.getTimestamp("updated_at");
        LocalDateTime now = LocalDateTime.now();
        s.setCreatedAt(c != null ? c.toLocalDateTime() : now);
        s.setUpdatedAt(u != null ? u.toLocalDateTime() : now);
        return s;
    }
}