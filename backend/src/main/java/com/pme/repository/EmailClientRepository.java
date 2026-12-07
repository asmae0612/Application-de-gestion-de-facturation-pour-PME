package com.pme.repository;

import com.pme.exception.AppException;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Lit l'e-mail et le nom d'affichage d'un client.
 * Colonnes réelles : client(id, type, nom, prenom, email) et contact_client(client_id, email).
 */
public class EmailClientRepository {

    private final DataSource ds;

    public EmailClientRepository(DataSource ds) {
        this.ds = ds;
    }

    // E-mail d'un contact si client professionnel, sinon e-mail du client (avec fallback).
    public String findEmail(int clientId) {
        String sql = """
                SELECT CASE
                    WHEN UPPER(COALESCE(c.type, '')) IN ('PROFESSIONNEL', 'PRO', 'ENTREPRISE') THEN
                        COALESCE(
                            (SELECT cc.email FROM contact_client cc
                             WHERE cc.client_id = c.id AND cc.email IS NOT NULL AND TRIM(cc.email) <> ''
                             ORDER BY cc.id LIMIT 1),
                            c.email
                        )
                    ELSE
                        COALESCE(
                            c.email,
                            (SELECT cc.email FROM contact_client cc
                             WHERE cc.client_id = c.id AND cc.email IS NOT NULL AND TRIM(cc.email) <> ''
                             ORDER BY cc.id LIMIT 1)
                        )
                END AS valeur
                FROM client c
                WHERE c.id = ?
                """;
        return lireTexte(sql, clientId);
    }

    // Nom d'affichage : nom (souvent raison sociale pour un pro) + prénom si présent.
    public String findNom(int clientId) {
        String nom = lireTexte("""
                SELECT TRIM(COALESCE(nom, '') || ' ' || COALESCE(prenom, '')) AS valeur
                FROM client WHERE id = ?
                """, clientId);
        return nom == null ? "" : nom;
    }

    private String lireTexte(String sql, int clientId) {
        try (Connection conn = ds.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, clientId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString("valeur") : null;
            }
        } catch (SQLException e) {
            throw new AppException(500, "Erreur de lecture du client : " + e.getMessage());
        }
    }
}