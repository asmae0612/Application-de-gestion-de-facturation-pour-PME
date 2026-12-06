package com.pme.repository;

import com.pme.exception.RepositoryException;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class DevisVersionRepository {

    private final DataSource ds;

    public DevisVersionRepository(DataSource ds) {
        this.ds = ds;
    }

    public void insert(Connection conn, int devisId, int numeroVersion, String contenuJson,
                       BigDecimal totalTtc, String motif) {
        String sql = "INSERT INTO devis_version (devis_id, numero_version, contenu, total_ttc, motif) "
                + "VALUES (?, ?, ?::jsonb, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, devisId);
            ps.setInt(2, numeroVersion);
            ps.setString(3, contenuJson);
            ps.setBigDecimal(4, totalTtc);
            ps.setString(5, motif);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RepositoryException("Erreur d'enregistrement de la version", e);
        }
    }

    public List<Map<String, Object>> findByDevis(int devisId) {
        String sql = "SELECT numero_version, total_ttc, motif, created_at::text AS date, contenu::text AS contenu "
                + "FROM devis_version WHERE devis_id = ? ORDER BY numero_version";
        List<Map<String, Object>> result = new ArrayList<>();
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, devisId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> v = new HashMap<>();
                    v.put("version", rs.getInt("numero_version"));
                    v.put("totalTtc", rs.getBigDecimal("total_ttc"));
                    v.put("motif", rs.getString("motif"));
                    v.put("date", rs.getString("date"));
                    v.put("contenu", rs.getString("contenu"));
                    result.add(v);
                }
            }
        } catch (SQLException e) {
            throw new RepositoryException("Erreur de lecture des versions", e);
        }
        return result;
    }
}