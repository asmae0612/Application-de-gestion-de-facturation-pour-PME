package com.pme.repository;

import com.pme.domain.Utilisateur;
import com.pme.exception.RepositoryException;

import javax.sql.DataSource;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class UtilisateurRepository {

    private final DataSource ds;

    public UtilisateurRepository(DataSource ds) {
        this.ds = ds;
    }

    public List<Utilisateur> findAll() {
        String sql = """
                SELECT id, username, email, nom, role, actif, created_at
                FROM utilisateur
                ORDER BY id
                """;
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<Utilisateur> list = new ArrayList<>();
            while (rs.next()) list.add(mapRow(rs, false));
            return list;
        } catch (SQLException e) {
            throw new RepositoryException("Erreur lecture utilisateurs", e);
        }
    }

    public Optional<Utilisateur> findById(int id) {
        String sql = """
                SELECT id, username, email, nom, role, actif, created_at
                FROM utilisateur
                WHERE id = ?
                """;
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs, false)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new RepositoryException("Erreur lecture utilisateur " + id, e);
        }
    }

    public Optional<Utilisateur> findByLogin(String login) {
        String sql = """
                SELECT id, username, email, password_hash, nom, role, actif, created_at
                FROM utilisateur
                WHERE LOWER(username) = LOWER(?) OR LOWER(email) = LOWER(?)
                LIMIT 1
                """;
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, login);
            ps.setString(2, login);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs, true)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new RepositoryException("Erreur recherche utilisateur", e);
        }
    }

    public Utilisateur save(Utilisateur u) {
        if (u.getId() == null) {
            return insert(u);
        }
        return update(u);
    }

    private Utilisateur insert(Utilisateur u) {
        String sql = """
                INSERT INTO utilisateur (username, email, password_hash, nom, role, actif, created_at)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                RETURNING id
                """;
        LocalDateTime created = u.getCreatedAt() != null ? u.getCreatedAt() : LocalDateTime.now();
        boolean actif = u.getActif() == null || u.getActif();

        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, u.getUsername());
            ps.setString(2, u.getEmail());
            ps.setString(3, u.getPasswordHash());
            ps.setString(4, u.getNom());
            ps.setString(5, u.getRole() != null ? u.getRole() : "USER");
            ps.setBoolean(6, actif);
            ps.setTimestamp(7, Timestamp.valueOf(created));
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) u.setId(rs.getInt("id"));
            }
            u.setActif(actif);
            u.setCreatedAt(created);
            return u;
        } catch (SQLException e) {
            throw new RepositoryException("Erreur creation utilisateur", e);
        }
    }

    private Utilisateur update(Utilisateur u) {
        String sql = """
                UPDATE utilisateur
                SET username = ?, email = ?, password_hash = COALESCE(?, password_hash),
                    nom = ?, role = ?, actif = ?
                WHERE id = ?
                """;
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, u.getUsername());
            ps.setString(2, u.getEmail());
            ps.setString(3, u.getPasswordHash());
            ps.setString(4, u.getNom());
            ps.setString(5, u.getRole());
            ps.setBoolean(6, Boolean.TRUE.equals(u.getActif()));
            ps.setInt(7, u.getId());
            ps.executeUpdate();
            return u;
        } catch (SQLException e) {
            throw new RepositoryException("Erreur mise a jour utilisateur " + u.getId(), e);
        }
    }

    public void updateActif(int id, boolean actif) {
        String sql = "UPDATE utilisateur SET actif = ? WHERE id = ?";
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setBoolean(1, actif);
            ps.setInt(2, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RepositoryException("Erreur mise a jour etat actif " + id, e);
        }
    }

    private Utilisateur mapRow(ResultSet rs, boolean includePassword) throws SQLException {
        Utilisateur u = new Utilisateur();
        u.setId(rs.getInt("id"));
        u.setUsername(rs.getString("username"));
        u.setEmail(rs.getString("email"));
        if (includePassword) u.setPasswordHash(rs.getString("password_hash"));
        u.setNom(rs.getString("nom"));
        u.setRole(rs.getString("role"));
        u.setActif(rs.getBoolean("actif"));
        Timestamp ts = rs.getTimestamp("created_at");
        if (ts != null) u.setCreatedAt(ts.toLocalDateTime());
        return u;
    }
}