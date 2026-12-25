package com.pme.service;

import com.pme.exception.RepositoryException;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Traitement quotidien des échéances (au démarrage, puis toutes les 24 h) :
 *  1. les factures échues et non soldées passent EN_RETARD ;
 *  2. si l'envoi d'e-mails est activé : relances des retards et rappels avant échéance.
 */
public class RetardScheduler {

    private final DataSource ds;
    private final RelanceService relanceService;
    private final AuditService audit;
    private final boolean envoiActif;

    public RetardScheduler(DataSource ds, RelanceService relanceService, AuditService audit,
                           boolean envoiActif) {
        this.ds = ds;
        this.relanceService = relanceService;
        this.audit = audit;
        this.envoiActif = envoiActif;
    }

    public void demarrer() {
        ScheduledExecutorService executeur = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "retard-scheduler");
            t.setDaemon(true);
            return t;
        });
        executeur.scheduleAtFixedRate(this::executer, 0, 24, TimeUnit.HOURS);
    }

    public void executer() {
        // Une exception non attrapée arrêterait définitivement la planification
        try {
            int retards = marquerRetards();
            int relances = envoiActif ? relanceService.relancerAutomatiquement() : 0;
            int rappels = envoiActif ? relanceService.rappelerEcheancesProches() : 0;
            System.out.println("[RETARDS] " + retards + " facture(s) passée(s) EN_RETARD, "
                    + relances + " relance(s), " + rappels + " rappel(s)");
        } catch (RuntimeException e) {
            System.err.println("[RETARDS] Échec du traitement : " + e.getMessage());
            e.printStackTrace();
        }
    }

    int marquerRetards() {
        String sql = """
                UPDATE facture SET statut = 'EN_RETARD', updated_at = now()
                WHERE type = 'FACTURE'
                  AND statut IN ('VALIDEE', 'PARTIELLEMENT_PAYEE')
                  AND date_echeance < CURRENT_DATE
                  AND total_ttc - montant_paye - montant_avoir > 0
                RETURNING id, numero
                """;
        try (Connection conn = ds.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            int total = 0;
            while (rs.next()) {
                audit.log(null, "RETARD", "FACTURE", rs.getInt("id"),
                        "Facture " + rs.getString("numero") + " passée EN_RETARD");
                total++;
            }
            return total;
        } catch (SQLException e) {
            throw new RepositoryException("Erreur de mise à jour des retards", e);
        }
    }
}
