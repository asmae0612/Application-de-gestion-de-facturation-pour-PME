package com.pme.rapport;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

// Top 5 des clients par chiffre d'affaires HT sur 12 mois
public class MeilleursClientsRapport implements RapportStrategy {

    public record LigneClient(int clientId, String nom, BigDecimal montant) {}

    @Override
    public String code() { return "meilleurs-clients"; }

    @Override
    public Object generer(Connection conn) throws SQLException {
        String sql = """
                WITH ventes AS (%s)
                SELECT c.id, concat_ws(' ', c.nom, c.prenom), SUM(v.ht) AS total
                FROM ventes v JOIN client c ON c.id = v.client_id
                WHERE v.date_emission >= date_trunc('month', CURRENT_DATE) - INTERVAL '11 months'
                GROUP BY c.id, c.nom, c.prenom
                HAVING SUM(v.ht) > 0
                ORDER BY total DESC
                LIMIT 5
                """.formatted(VENTES);
        List<LigneClient> resultat = new ArrayList<>();
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) resultat.add(new LigneClient(rs.getInt(1), rs.getString(2), rs.getBigDecimal(3)));
        }
        return resultat;
    }
}
