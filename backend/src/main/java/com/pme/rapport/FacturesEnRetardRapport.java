package com.pme.rapport;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class FacturesEnRetardRapport implements RapportStrategy {

    public record Retard(int id, String numero, String client, String echeance,
                         int joursRetard, BigDecimal reste) {}

    @Override
    public String code() { return "factures-en-retard"; }

    @Override
    public Object generer(Connection conn) throws SQLException {
        String sql = """
                SELECT f.id, f.numero, concat_ws(' ', c.nom, c.prenom), f.date_echeance,
                       CURRENT_DATE - f.date_echeance,
                       f.total_ttc - f.montant_paye - f.montant_avoir
                FROM facture f JOIN client c ON c.id = f.client_id
                WHERE f.type = 'FACTURE'
                  AND f.statut IN ('VALIDEE', 'PARTIELLEMENT_PAYEE', 'EN_RETARD')
                  AND f.date_echeance < CURRENT_DATE
                  AND f.total_ttc - f.montant_paye - f.montant_avoir > 0
                ORDER BY f.date_echeance
                """;
        List<Retard> resultat = new ArrayList<>();
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) resultat.add(new Retard(rs.getInt(1), rs.getString(2), rs.getString(3),
                    rs.getString(4), rs.getInt(5), rs.getBigDecimal(6)));
        }
        return resultat;
    }
}
