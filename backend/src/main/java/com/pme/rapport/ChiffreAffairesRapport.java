package com.pme.rapport;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

// Chiffre d'affaires HT des 12 derniers mois (les mois sans vente valent 0)
public class ChiffreAffairesRapport implements RapportStrategy {

    public record Mois(String mois, BigDecimal montant) {}

    @Override
    public String code() { return "chiffre-affaires"; }

    @Override
    public Object generer(Connection conn) throws SQLException {
        String sql = """
                WITH ventes AS (%s),
                mois AS (
                    SELECT generate_series(date_trunc('month', CURRENT_DATE) - INTERVAL '11 months',
                                           date_trunc('month', CURRENT_DATE), INTERVAL '1 month') AS m
                )
                SELECT to_char(m, 'YYYY-MM'), COALESCE(SUM(v.ht), 0)
                FROM mois LEFT JOIN ventes v ON date_trunc('month', v.date_emission) = m
                GROUP BY m ORDER BY m
                """.formatted(VENTES);
        List<Mois> resultat = new ArrayList<>();
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) resultat.add(new Mois(rs.getString(1), rs.getBigDecimal(2)));
        }
        return resultat;
    }
}
