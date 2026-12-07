package com.pme.service;

import com.pme.domain.Paiement;
import com.pme.exception.AppException;
import com.pme.exception.RepositoryException;
import com.pme.repository.PaiementRepository;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class PaiementService {

    private static final Set<String> MODES_VALIDES = Set.of(
            "ESPECES", "VIREMENT", "CHEQUE", "CARTE_EN_LIGNE"
    );

    private final PaiementRepository paiementRepository;
    private final DataSource ds;
    private final AuditService auditService;

    public PaiementService(PaiementRepository paiementRepository, DataSource ds, AuditService auditService) {
        this.paiementRepository = paiementRepository;
        this.ds = ds;
        this.auditService = auditService;
    }

    public List<Paiement> listerTous() {
        return paiementRepository.listerTous();
    }

    public List<Paiement> listerParClient(int clientId) {
        return paiementRepository.listerParClient(clientId);
    }

    public Paiement enregistrerPaiementSurFacture(int factureId, Paiement req, Integer userId) {
        if (req == null || req.getMontant() == null || req.getMontant().compareTo(BigDecimal.ZERO) <= 0) {
            throw new AppException(400, "Le montant du paiement doit être supérieur à 0");
        }
        String mode = req.getModePaiement() != null ? req.getModePaiement().trim().toUpperCase() : "VIREMENT";
        if (!MODES_VALIDES.contains(mode)) {
            throw new AppException(400, "Mode de paiement invalide (ESPECES, VIREMENT, CHEQUE, CARTE_EN_LIGNE)");
        }

        try (Connection conn = ds.getConnection()) {
            conn.setAutoCommit(false);
            try {
                // 1. Verrouiller et lire la facture concernée
                String sqlSelect = """
                    SELECT id, numero, client_id, date_echeance, statut, total_ttc, COALESCE(montant_paye, 0) AS montant_paye
                    FROM facture
                    WHERE id = ?
                    FOR UPDATE
                    """;
                int clientId;
                String numeroFacture;
                String ancienStatut;
                LocalDate dateEcheance;
                BigDecimal totalTtc;
                BigDecimal dejaPaye;

                try (PreparedStatement ps = conn.prepareStatement(sqlSelect)) {
                    ps.setInt(1, factureId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new AppException(404, "Facture introuvable");
                        }
                        clientId = rs.getInt("client_id");
                        numeroFacture = rs.getString("numero");
                        ancienStatut = rs.getString("statut");
                        Date de = rs.getDate("date_echeance");
                        dateEcheance = de != null ? de.toLocalDate() : null;
                        totalTtc = rs.getBigDecimal("total_ttc");
                        dejaPaye = rs.getBigDecimal("montant_paye");
                    }
                }

                if ("ANNULEE".equalsIgnoreCase(ancienStatut)) {
                    throw new AppException(400, "Impossible d'encaisser une facture annulée");
                }

                BigDecimal resteAPayer = totalTtc.subtract(dejaPaye);
                if (resteAPayer.compareTo(BigDecimal.ZERO) <= 0) {
                    throw new AppException(400, "Cette facture est déjà entièrement payée");
                }
                if (req.getMontant().compareTo(resteAPayer) > 0) {
                    throw new AppException(400, "Le montant dépasse le reste à payer (" + resteAPayer + ")");
                }

                // 2. Préparer et insérer le paiement
                Paiement p = new Paiement();
                p.setClientId(clientId);
                p.setDatePaiement(req.getDatePaiement() != null ? req.getDatePaiement() : LocalDate.now());
                p.setModePaiement(mode);
                p.setMontant(req.getMontant());
                String ref = (req.getReference() != null && !req.getReference().isBlank())
                        ? req.getReference().trim()
                        : "PAY-" + LocalDate.now().getYear() + "-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
                p.setReference(ref);
                String noteFacture = "Facture " + numeroFacture;
                p.setNotes(req.getNotes() != null && !req.getNotes().isBlank()
                        ? noteFacture + " - " + req.getNotes().trim()
                        : noteFacture);

                Paiement saved = paiementRepository.inserer(conn, p);

                // 3. Mettre à jour montant_paye et statut de la facture
                BigDecimal nouveauPaye = dejaPaye.add(req.getMontant());
                String nouveauStatut;
                if (nouveauPaye.compareTo(totalTtc) >= 0) {
                    nouveauStatut = "PAYEE";
                } else if (dateEcheance != null && LocalDate.now().isAfter(dateEcheance)) {
                    nouveauStatut = "EN_RETARD";
                } else {
                    nouveauStatut = "PARTIELLEMENT_PAYEE";
                }

                String sqlUpdate = """
                    UPDATE facture
                    SET montant_paye = ?, statut = ?, updated_at = NOW()
                    WHERE id = ?
                    """;
                try (PreparedStatement psUp = conn.prepareStatement(sqlUpdate)) {
                    psUp.setBigDecimal(1, nouveauPaye);
                    psUp.setString(2, nouveauStatut);
                    psUp.setInt(3, factureId);
                    psUp.executeUpdate();
                }

                conn.commit();

                // 4. Journal d'audit
                if (auditService != null) {
                    auditService.log(
                            userId,
                            "ENREGISTRER_PAIEMENT",
                            "PAIEMENT",
                            saved.getId(),
                            "Paiement " + saved.getReference() + " de " + saved.getMontant()
                                    + " sur facture " + numeroFacture + " (" + ancienStatut + " -> " + nouveauStatut + ")"
                    );
                }

                return saved;
            } catch (Exception e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (AppException e) {
            throw e;
        } catch (SQLException e) {
            throw new RepositoryException("Erreur transactionnelle lors du paiement", e);
        }
    }

    /**
     * Marque automatiquement en EN_RETARD les factures non soldées dont la date d'échéance est dépassée.
     */
    public int verifierFacturesEnRetard(Integer userId) {
        String sql = """
            UPDATE facture
            SET statut = 'EN_RETARD', updated_at = NOW()
            WHERE date_echeance < CURRENT_DATE
              AND COALESCE(montant_paye, 0) < total_ttc
              AND statut NOT IN ('PAYEE', 'ANNULEE', 'EN_RETARD')
            """;
        try (Connection conn = ds.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            int updated = ps.executeUpdate();
            if (updated > 0 && auditService != null) {
                auditService.log(userId, "DETECTION_RETARD", "FACTURE", null,
                        updated + " facture(s) passée(s) en EN_RETARD");
            }
            return updated;
        } catch (SQLException e) {
            throw new RepositoryException("Erreur lors de la vérification des retards", e);
        }
    }
}