package com.pme.repository;

import com.pme.domain.Fournisseur;
import com.pme.exception.RepositoryException;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class FournisseurRepository {

    private final DataSource ds;

    public FournisseurRepository(DataSource ds) {
        this.ds = ds;
    }

    public List<Fournisseur> findAll() {
        String sql = """
            SELECT id, code, nom, email, telephone, adresse, ice, actif, created_at, updated_at
            FROM fournisseur
            ORDER BY id DESC
            """;
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<Fournisseur> list = new ArrayList<>();
            while (rs.next()) {
                list.add(map(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new RepositoryException("SQL findAll fournisseur", e);
        }
    }

    public Optional<Fournisseur> findById(int id) {
        String sql = """
            SELECT id, code, nom, email, telephone, adresse, ice, actif, created_at, updated_at
            FROM fournisseur
            WHERE id = ?
            """;
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new RepositoryException("SQL findById fournisseur", e);
        }
    }

    public Fournisseur insert(Fournisseur f) {
        String sql = """
            INSERT INTO fournisseur (code, nom, email, telephone, adresse, ice, actif, created_at, updated_at)
            VALUES ('TEMP', ?, ?, ?, ?, ?, ?, ?, ?)
            RETURNING id
            """;
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime createdAt = f.getCreatedAt() != null ? f.getCreatedAt() : now;
        try (Connection c = ds.getConnection()) {
            c.setAutoCommit(false);
            try (PreparedStatement ps = c.prepareStatement(sql);
                 PreparedStatement code = c.prepareStatement("UPDATE fournisseur SET code = ? WHERE id = ?")) {
                setChamps(ps, f);
                ps.setTimestamp(7, Timestamp.valueOf(createdAt));
                ps.setTimestamp(8, Timestamp.valueOf(now));
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    f.setId(rs.getInt("id"));
                }
                f.setCode(String.format("FRN-%03d", f.getId()));
                code.setString(1, f.getCode());
                code.setInt(2, f.getId());
                code.executeUpdate();
                c.commit();
                f.setCreatedAt(createdAt);
                return f;
            } catch (SQLException e) {
                c.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new RepositoryException("SQL insert fournisseur", e);
        }
    }

    public Fournisseur update(Fournisseur f) {
        String sql = """
            UPDATE fournisseur
            SET nom = ?, email = ?, telephone = ?, adresse = ?, ice = ?, actif = ?,
                updated_at = CURRENT_TIMESTAMP
            WHERE id = ?
            """;
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            setChamps(ps, f);
            ps.setInt(7, f.getId());
            ps.executeUpdate();
            return f;
        } catch (SQLException e) {
            throw new RepositoryException("SQL update fournisseur", e);
        }
    }

    public void deactivate(int id) {
        String sql = "UPDATE fournisseur SET actif = false, updated_at = CURRENT_TIMESTAMP WHERE id = ?";
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RepositoryException("SQL deactivate fournisseur", e);
        }
    }

    private void setChamps(PreparedStatement ps, Fournisseur f) throws SQLException {
        ps.setString(1, f.getNom());
        ps.setString(2, f.getEmail());
        ps.setString(3, f.getTelephone());
        ps.setString(4, f.getAdresse());
        ps.setString(5, f.getIce());
        ps.setBoolean(6, Boolean.TRUE.equals(f.getActif()));
    }

    private Fournisseur map(ResultSet rs) throws SQLException {
        Fournisseur f = new Fournisseur();
        f.setId(rs.getInt("id"));
        f.setCode(rs.getString("code"));
        f.setNom(rs.getString("nom"));
        f.setEmail(rs.getString("email"));
        f.setTelephone(rs.getString("telephone"));
        f.setAdresse(rs.getString("adresse"));
        f.setIce(rs.getString("ice"));
        f.setActif(rs.getBoolean("actif"));
        Timestamp ts = rs.getTimestamp("created_at");
        if (ts != null) {
            f.setCreatedAt(ts.toLocalDateTime());
        }
        return f;
    }
}