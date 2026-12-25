package com.pme.service;

import com.pme.exception.AppException;
import com.pme.exception.RepositoryException;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class RapportService {

    private final DataSource ds;

    public RapportService(DataSource ds) {
        this.ds = ds;
    }

    public Object generer(String code) {
        String cle = code == null ? "" : code.trim().toLowerCase(Locale.ROOT).replace('-', '_');
        try (Connection conn = ds.getConnection()) {
            return switch (cle) {
                case "indicateurs" -> indicateurs(conn);
                case "chiffre_affaires" -> chiffreAffaires(conn);
                case "meilleurs_clients" -> meilleursClients(conn);
                case "factures_en_retard" -> facturesEnRetard(conn);
                default -> throw new AppException(404, "Rapport inconnu : " + code);
            };
        } catch (SQLException e) {
            throw new RepositoryException("Erreur SQL rapport " + code, e);
        }
    }

    private Map<String, Object> indicateurs(Connection conn) throws SQLException {
        String sql = """
                SELECT
                    COALESCE((SELECT SUM(total_ht) FROM facture
                        WHERE statut IN ('VALIDEE', 'PAYEE_PARTIELLEMENT', 'PAYEE')
                          AND date_trunc('month', date_emission) = date_trunc('month', CURRENT_DATE)), 0) AS ca_mois,
                    COALESCE((SELECT SUM(montant) FROM paiement
                        WHERE date_trunc('month', date_paiement) = date_trunc('month', CURRENT_DATE)), 0) AS encaisse_mois,
                    COALESCE((SELECT SUM(total_ttc - montant_paye) FROM facture
                        WHERE statut IN ('VALIDEE', 'PAYEE_PARTIELLEMENT', 'EN_RETARD')), 0) AS reste_a_encaisser,
                    COALESCE((SELECT SUM(total_ttc - montant_paye) FROM facture
                        WHERE statut = 'EN_RETARD'), 0) AS montant_en_retard,
                    COALESCE((SELECT COUNT(*) FROM facture
                        WHERE statut = 'EN_RETARD'), 0) AS factures_en_retard
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            Map<String, Object> res = new LinkedHashMap<>();
            res.put("caMois", rs.getBigDecimal("ca_mois"));
            res.put("encaisseMois", rs.getBigDecimal("encaisse_mois"));
            res.put("resteAEncaisser", rs.getBigDecimal("reste_a_encaisser"));
            res.put("montantEnRetard", rs.getBigDecimal("montant_en_retard"));
            res.put("facturesEnRetard", rs.getInt("factures_en_retard"));
            return res;
        }
    }

    private List<Object> chiffreAffaires(Connection conn) throws SQLException {
        String sql = """
                SELECT to_char(date_trunc('month', date_emission), 'YYYY-MM') AS mois,
                       COALESCE(SUM(total_ht), 0) AS montant
                FROM facture
                WHERE statut IN ('VALIDEE', 'PAYEE_PARTIELLEMENT', 'PAYEE')
                  AND date_emission >= date_trunc('month', CURRENT_DATE) - INTERVAL '11 months'
                GROUP BY 1
                ORDER BY 1
                """;
        List<Object> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("mois", rs.getString("mois"));
                row.put("montant", rs.getBigDecimal("montant"));
                list.add(row);
            }
            return list;
        }
    }

    private List<Object> meilleursClients(Connection conn) throws SQLException {
        String sql = """
                SELECT cl.nom AS nom, COALESCE(SUM(f.total_ht), 0) AS montant
                FROM facture f
                JOIN client cl ON cl.id = f.client_id
                WHERE f.statut IN ('VALIDEE', 'PAYEE_PARTIELLEMENT', 'PAYEE')
                  AND f.date_emission >= CURRENT_DATE - INTERVAL '12 months'
                GROUP BY cl.id, cl.nom
                ORDER BY montant DESC
                LIMIT 5
                """;
        List<Object> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("nom", rs.getString("nom"));
                row.put("montant", rs.getBigDecimal("montant"));
                list.add(row);
            }
            return list;
        }
    }

    private List<Object> facturesEnRetard(Connection conn) throws SQLException {
        String sql = """
                SELECT f.id, f.numero, cl.nom AS client, f.date_echeance AS echeance,
                       GREATEST(0, (CURRENT_DATE - f.date_echeance)) AS jours_retard,
                       (f.total_ttc - f.montant_paye) AS reste
                FROM facture f
                JOIN client cl ON cl.id = f.client_id
                WHERE f.statut = 'EN_RETARD'
                ORDER BY f.date_echeance
                """;
        List<Object> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("id", rs.getLong("id"));
                row.put("numero", rs.getString("numero"));
                row.put("client", rs.getString("client"));
                row.put("echeance", rs.getDate("echeance").toString());
                row.put("joursRetard", rs.getInt("jours_retard"));
                row.put("reste", rs.getBigDecimal("reste"));
                list.add(row);
            }
            return list;
        }
    }
}