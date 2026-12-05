package com.pme.service;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AuditService {

    private final DataSource ds;

    public AuditService(DataSource ds) {
        this.ds = ds;
    }

    // Enregistre une trace : qui, quoi, sur quoi
    public void log(Integer userId, String action, String entite, Object entiteId, String details) {
        String sql = "INSERT INTO audit_log (utilisateur_id, action, entite, entite_id, details) "
                + "VALUES (?, ?, ?, ?, to_jsonb(?::text))";
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setObject(1, userId);
            ps.setString(2, action);
            ps.setString(3, entite);
            ps.setString(4, String.valueOf(entiteId));
            ps.setString(5, details);
            ps.executeUpdate();
        } catch (Exception e) {
            e.printStackTrace(); // l'audit ne doit jamais bloquer le reste
        }
    }

    // Lit les 100 dernières traces
    public List<Map<String, Object>> recent() {
        String sql = "SELECT id, utilisateur_id, action, entite, entite_id, details::text AS details, "
                + "created_at::text AS created_at FROM audit_log ORDER BY id DESC LIMIT 100";
        List<Map<String, Object>> result = new ArrayList<>();
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Map<String, Object> ligne = new HashMap<>();
                ligne.put("id", rs.getInt("id"));
                ligne.put("utilisateurId", rs.getObject("utilisateur_id"));
                ligne.put("action", rs.getString("action"));
                ligne.put("entite", rs.getString("entite"));
                ligne.put("entiteId", rs.getString("entite_id"));
                ligne.put("details", rs.getString("details"));
                ligne.put("date", rs.getString("created_at"));
                result.add(ligne);
            }
        } catch (Exception e) {
            throw new RuntimeException("Erreur de lecture de l'audit", e);
        }
        return result;
    }
}