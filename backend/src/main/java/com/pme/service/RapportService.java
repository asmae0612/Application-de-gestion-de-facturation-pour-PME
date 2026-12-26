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

    // Ventes HT signées : factures en positif, avoirs en négatif.
    // Une facture annulée PAR un avoir reste comptée, sinon l'avoir serait déduit deux fois.
    private static final String VENTES = """
            (SELECT client_id, date_emission,
                    CASE WHEN type = 'AVOIR' THEN -total_ht ELSE total_ht END AS ht
             FROM facture
             WHERE type = 'AVOIR'
                OR (statut <> 'BROUILLON' AND (statut <> 'ANNULEE' OR montant_avoir > 0))
            ) v
            """;

    // Factures non soldées, avoirs déduits
    private static final String CREANCES = """
            (SELECT total_ttc - montant_paye - montant_avoir AS reste, date_echeance
             FROM facture
             WHERE type = 'FACTURE'
               AND statut IN ('VALIDEE', 'PARTIELLEMENT_PAYEE', 'EN_RETARD')
               AND total_ttc - montant_paye - montant_avoir > 0
            ) c
            """;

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
                  (SELECT COALESCE(SUM(ht), 0) FROM %1$s
                     WHERE date_trunc('month', date_emission) = date_trunc('month', CURRENT_DATE)) AS ca_mois,
                  (SELECT COALESCE(SUM(montant), 0) FROM paiement
                     WHERE date_trunc('month', date_paiement) = date_trunc('month', CURRENT_DATE)) AS encaisse_mois,
                  (SELECT COALESCE(SUM(reste), 0) FROM %2$s) AS reste_a_encaisser,
                  (SELECT COALESCE(SUM(reste), 0) FROM %2$s
                     WHERE date_echeance < CURRENT_DATE) AS montant_en_retard,
                  (SELECT COUNT(*) FROM %2$s
                     WHERE date_echeance < CURRENT_DATE) AS factures_en_retard
                """.formatted(VENTES, CREANCES);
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
                       SUM(ht) AS montant
                FROM %s
                WHERE date_emission >= date_trunc('month', CURRENT_DATE) - INTERVAL '11 months'
                GROUP BY 1
                ORDER BY 1
                """.formatted(VENTES);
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
                SELECT cl.nom AS nom, SUM(v.ht) AS montant
                FROM %s
                JOIN client cl ON cl.id = v.client_id
                WHERE v.date_emission >= date_trunc('month', CURRENT_DATE) - INTERVAL '11 months'
                GROUP BY cl.id, cl.nom
                HAVING SUM(v.ht) > 0
                ORDER BY montant DESC
                LIMIT 5
                """.formatted(VENTES);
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
                       CURRENT_DATE - f.date_echeance AS jours_retard,
                       f.total_ttc - f.montant_paye - f.montant_avoir AS reste
                FROM facture f
                JOIN client cl ON cl.id = f.client_id
                WHERE f.type = 'FACTURE'
                  AND f.statut IN ('VALIDEE', 'PARTIELLEMENT_PAYEE', 'EN_RETARD')
                  AND f.date_echeance < CURRENT_DATE
                  AND f.total_ttc - f.montant_paye - f.montant_avoir > 0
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