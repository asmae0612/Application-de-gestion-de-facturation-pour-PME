package com.pme.rapport;

import java.sql.Connection;
import java.sql.SQLException;

// Pattern Strategy : chaque rapport a sa propre classe
public interface RapportStrategy {

    // Ventes HT signées : factures émises en positif, avoirs en négatif.
    // Une facture annulée PAR un avoir reste comptée, sinon l'avoir serait déduit deux fois.
    String VENTES = """
            SELECT client_id, date_emission,
                   CASE WHEN type = 'AVOIR' THEN -total_ht ELSE total_ht END AS ht
            FROM facture
            WHERE type = 'AVOIR'
               OR (statut <> 'BROUILLON' AND (statut <> 'ANNULEE' OR montant_avoir > 0))
            """;

    // Nom utilisé dans l'URL : /api/rapports/{code}
    String code();

    Object generer(Connection conn) throws SQLException;
}
