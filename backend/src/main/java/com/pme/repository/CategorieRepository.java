package com.pme.repository;

import com.pme.domain.Categorie;
import com.pme.exception.AppException;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class CategorieRepository {

    private final DataSource ds;

    public CategorieRepository(DataSource ds) {
        this.ds = ds;
    }

    public List<Categorie> findAll(String type, Boolean actifOnly) {
        StringBuilder sql = new StringBuilder("SELECT id, nom, description, type, actif FROM categorie WHERE 1=1");
        List<Object> params = new ArrayList<>();

        if (type != null && !type.isBlank()) {
            sql.append(" AND UPPER(type) = ?");
            params.add(type.trim().toUpperCase());
        }
        if (Boolean.TRUE.equals(actifOnly)) {
            sql.append(" AND actif = true");
        }
        sql.append(" ORDER BY nom ASC, id ASC");

        try (Connection conn = ds.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                List<Categorie> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(mapCategorie(rs));
                }
                return list;
            }
        } catch (SQLException e) {
            throw new AppException(500, "Erreur SQL categories");
        }
    }

    public Optional<Categorie> findById(int id) {
        String sql = "SELECT id, nom, description, type, actif FROM categorie WHERE id = ?";
        try (Connection conn = ds.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapCategorie(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new AppException(500, "Erreur SQL categorie " + id);
        }
    }

    public Categorie save(Categorie c) {
        try (Connection conn = ds.getConnection()) {
            if (c.getId() == null) {
                String sql = """
                        INSERT INTO categorie (nom, description, type, actif)
                        VALUES (?, ?, ?, ?) RETURNING id
                        """;
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setString(1, c.getNom());
                    ps.setString(2, c.getDescription());
                    ps.setString(3, c.getType());
                    ps.setBoolean(4, c.getActif() == null || c.getActif());
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            c.setId(rs.getInt("id"));
                        }
                    }
                }
            } else {
                String sql = """
                        UPDATE categorie
                        SET nom = ?, description = ?, type = ?, actif = ?
                        WHERE id = ?
                        """;
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setString(1, c.getNom());
                    ps.setString(2, c.getDescription());
                    ps.setString(3, c.getType());
                    ps.setBoolean(4, c.getActif() == null || c.getActif());
                    ps.setInt(5, c.getId());
                    int updated = ps.executeUpdate();
                    if (updated == 0) {
                        throw new AppException(404, "Categorie introuvable : " + c.getId());
                    }
                }
            }
            return findById(c.getId()).orElse(c);
        } catch (SQLException e) {
            throw new AppException(500, "Erreur SQL sauvegarde categorie");
        }
    }

    private Categorie mapCategorie(ResultSet rs) throws SQLException {
        Categorie c = new Categorie();
        c.setId(rs.getInt("id"));
        c.setNom(rs.getString("nom"));
        c.setDescription(rs.getString("description"));
        c.setType(rs.getString("type"));
        c.setActif((Boolean) rs.getObject("actif"));
        return c;
    }
}