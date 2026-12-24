package com.pme.rapport;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public class IndicateursRapport implements RapportStrategy {

    public record Indicateurs(BigDecimal caMois, BigDecimal encaisseMois,
                              BigDecimal resteAEncaisser, BigDecimal montantEnRetard, int facturesEnRetard) {}

    @Override
    public String code() { return "indicateurs"; }

    @Override
    public Object generer(Connection conn) throws SQLException {
        String sql = """
                WITH ventes AS (%s),
                creances AS (
                    SELECT total_ttc - montant_paye - montant_avoir AS reste, date_echeance
                    FROM facture
                    WHERE type = 'FACTURE' AND statut IN ('VALIDEE', 'PARTIELLEMENT_PAYEE', 'EN_RETARD')
                )
                SELECT
                  (SELECT COALESCE(SUM(ht), 0) FROM ventes
                     WHERE date_trunc('month', date_emission) = date_trunc('month', CURRENT_DATE)),
                  (SELECT COALESCE(SUM(montant), 0) FROM paiement
                     WHERE date_trunc('month', date_paiement) = date_trunc('month', CURRENT_DATE)),
                  (SELECT COALESCE(SUM(reste), 0) FROM creances WHERE reste > 0),
                  (SELECT COALESCE(SUM(reste), 0) FROM creances WHERE reste > 0 AND date_echeance < CURRENT_DATE),
                  (SELECT COUNT(*) FROM creances WHERE reste > 0 AND date_echeance < CURRENT_DATE)
                """.formatted(VENTES);
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            rs.next();
            return new Indicateurs(rs.getBigDecimal(1), rs.getBigDecimal(2), rs.getBigDecimal(3),
                    rs.getBigDecimal(4), rs.getInt(5));
        }
    }
}
