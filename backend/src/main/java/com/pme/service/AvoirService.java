package com.pme.service;

import com.pme.exception.AppException;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AvoirService {

    private static final BigDecimal CENT = new BigDecimal("100");

    private final DataSource ds;
    private final AuditService audit;

    public AvoirService(DataSource ds, AuditService audit) {
        this.ds = ds;
        this.audit = audit;
    }

    private record Ligne(int origineId, int quantite, BigDecimal ht, BigDecimal tva) {
    }

    public int creer(int factureId, Map<Integer, Integer> demandes, String motif, Integer userId) {
        if (motif == null || motif.isBlank()) {
            throw new AppException(400, "Le motif de l'avoir est obligatoire");
        }

        int avoirId;
        String numero;
        try (Connection conn = ds.getConnection()) {
            conn.setAutoCommit(false);
            try {
                String statut;
                BigDecimal ttc, paye, dejaAvoir;
                try (PreparedStatement ps = conn.prepareStatement(
                        "SELECT type, statut, total_ttc, montant_paye, montant_avoir FROM facture WHERE id = ? FOR UPDATE")) {
                    ps.setInt(1, factureId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new AppException(404, "Facture introuvable : " + factureId);
                        }
                        if ("AVOIR".equals(rs.getString("type"))) {
                            throw new AppException(400, "Impossible de faire un avoir sur un avoir");
                        }
                        statut = rs.getString("statut");
                        ttc = rs.getBigDecimal("total_ttc");
                        paye = rs.getBigDecimal("montant_paye");
                        dejaAvoir = rs.getBigDecimal("montant_avoir");
                    }
                }

                if (!List.of("VALIDEE", "PARTIELLEMENT_PAYEE", "EN_RETARD").contains(statut)) {
                    throw new AppException(409, "Avoir impossible sur une facture " + statut);
                }

                List<Ligne> lignes = preparerLignes(conn, factureId, demandes);
                if (lignes.isEmpty()) {
                    throw new AppException(400, "Aucune quantité restante à créditer sur cette facture");
                }

                BigDecimal ht = lignes.stream().map(Ligne::ht).reduce(BigDecimal.ZERO, BigDecimal::add);
                BigDecimal tva = lignes.stream().map(Ligne::tva).reduce(BigDecimal.ZERO, BigDecimal::add);
                BigDecimal total = ht.add(tva);
                BigDecimal reste = ttc.subtract(paye).subtract(dejaAvoir);

                if (total.signum() <= 0) {
                    throw new AppException(400, "Rien à créditer");
                }
                if (total.compareTo(reste) > 0) {
                    throw new AppException(
                            400,
                            "L'avoir (" + total + " DH) dépasse le reste à payer (" + reste + " DH)"
                    );
                }

                try (PreparedStatement ps = conn.prepareStatement("""
                        INSERT INTO facture (numero, client_id, date_emission, statut, total_ht, total_tva,
                                             total_ttc, type, facture_origine_id, notes)
                        SELECT ?, client_id, ?, 'AVOIR_EMIS', ?, ?, ?, 'AVOIR', id, ?
                        FROM facture WHERE id = ?
                        RETURNING id
                        """)) {
                    ps.setString(1, "T" + System.nanoTime());
                    ps.setObject(2, LocalDate.now());
                    ps.setBigDecimal(3, ht);
                    ps.setBigDecimal(4, tva);
                    ps.setBigDecimal(5, total);
                    ps.setString(6, motif.trim());
                    ps.setInt(7, factureId);
                    try (ResultSet rs = ps.executeQuery()) {
                        rs.next();
                        avoirId = rs.getInt(1);
                    }
                }

                numero = String.format("AV-%d-%04d", LocalDate.now().getYear(), avoirId);
                executer(conn, "UPDATE facture SET numero = ? WHERE id = ?", numero, avoirId);

                for (Ligne l : lignes) {
                    executer(conn, """
                            INSERT INTO facture_ligne (facture_id, produit_id, service_id, designation, quantite,
                                                       prix_unitaire, remise, taux_tva, total_ht, ligne_origine_id)
                            SELECT ?, produit_id, service_id, designation, ?, prix_unitaire, remise, taux_tva, ?, id
                            FROM facture_ligne WHERE id = ?
                            """, avoirId, l.quantite(), l.ht(), l.origineId());
                }

                String nouveau = statut;
                if (total.compareTo(reste) == 0) {
                    nouveau = paye.signum() == 0 ? "ANNULEE" : "PAYEE";
                }
                executer(
                        conn,
                        "UPDATE facture SET montant_avoir = montant_avoir + ?, statut = ?, updated_at = now() WHERE id = ?",
                        total,
                        nouveau,
                        factureId
                );
                conn.commit();
            } catch (RuntimeException | SQLException e) {
                conn.rollback();
                if (e instanceof AppException ae) throw ae;
                e.printStackTrace();
                throw new AppException(500, "Erreur SQL création avoir");
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new AppException(500, "Erreur connexion SQL");
        }

        audit.log(userId, "CREATION", "AVOIR", avoirId, numero + " sur facture " + factureId + " : " + motif.trim());
        return avoirId;
    }

    private List<Ligne> preparerLignes(Connection conn, int factureId, Map<Integer, Integer> demandes)
            throws SQLException {
        String sql = """
                SELECT o.id, o.quantite, o.total_ht, o.taux_tva,
                       COALESCE(SUM(a.quantite), 0) AS qte_creditee,
                       COALESCE(SUM(a.total_ht), 0) AS ht_credite,
                       COALESCE(SUM(ROUND(a.total_ht * a.taux_tva / 100, 2)), 0) AS tva_creditee
                FROM facture_ligne o
                LEFT JOIN facture_ligne a ON a.ligne_origine_id = o.id
                WHERE o.facture_id = ?
                GROUP BY o.id, o.quantite, o.total_ht, o.taux_tva
                ORDER BY o.id
                """;

        Map<Integer, Integer> restantes = new HashMap<>();
        if (demandes != null) {
            for (Map.Entry<Integer, Integer> entry : demandes.entrySet()) {
                if (entry.getValue() != null && entry.getValue() > 0) {
                    restantes.put(entry.getKey(), entry.getValue());
                }
            }
        }
        boolean total = restantes.isEmpty();

        List<Ligne> res = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, factureId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int id = rs.getInt("id");
                    int quantite = rs.getInt("quantite");
                    int disponible = Math.max(0, quantite - rs.getInt("qte_creditee"));

                    Integer demande;
                    if (total) {
                        if (disponible == 0) continue;
                        demande = disponible;
                    } else {
                        if (!restantes.containsKey(id)) continue;
                        demande = restantes.remove(id);
                        if (disponible <= 0) {
                            throw new AppException(400, "Ligne " + id + " : déjà entièrement créditée");
                        }
                        if (demande <= 0 || demande > disponible) {
                            throw new AppException(
                                    400,
                                    "Ligne " + id + " : quantité possible entre 1 et " + disponible
                            );
                        }
                    }

                    BigDecimal htOrigine = rs.getBigDecimal("total_ht");
                    BigDecimal taux = rs.getBigDecimal("taux_tva");
                    BigDecimal ht;
                    BigDecimal tva;

                    if (demande == disponible) {
                        ht = htOrigine.subtract(rs.getBigDecimal("ht_credite"));
                        BigDecimal tvaOrigine = htOrigine.multiply(taux).divide(CENT, 2, RoundingMode.HALF_UP);
                        tva = tvaOrigine.subtract(rs.getBigDecimal("tva_creditee"));
                    } else {
                        ht = htOrigine
                                .multiply(BigDecimal.valueOf(demande))
                                .divide(BigDecimal.valueOf(quantite), 2, RoundingMode.HALF_UP);
                        tva = ht.multiply(taux).divide(CENT, 2, RoundingMode.HALF_UP);
                    }
                    res.add(new Ligne(id, demande, ht, tva));
                }
            }
        }

        if (!restantes.isEmpty()) {
            throw new AppException(400, "Ligne inconnue sur cette facture : " + restantes.keySet());
        }
        return res;
    }

    private void executer(Connection conn, String sql, Object... params) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            ps.executeUpdate();
        }
    }
}