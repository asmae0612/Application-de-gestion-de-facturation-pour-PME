package com.pme.service;

import com.pme.domain.Facture;
import com.pme.domain.Paiement;
import com.pme.domain.PaiementFacture;
import com.pme.exception.AppException;
import com.pme.exception.RepositoryException;
import com.pme.repository.FactureRepository;
import com.pme.repository.PaiementFactureRepository;
import com.pme.repository.PaiementRepository;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public class PaiementService {

    private static final Set<String> MODES = Set.of("ESPECES", "VIREMENT", "CHEQUE", "CARTE");
    private static final Set<String> PAYABLES = Set.of("VALIDEE", "PARTIELLEMENT_PAYEE", "EN_RETARD");

    private final PaiementRepository repo;
    private final PaiementFactureRepository allocRepo;
    private final FactureRepository factureRepo;
    private final DataSource ds;
    private final AuditService audit;

    public PaiementService(PaiementRepository repo, PaiementFactureRepository allocRepo,
                           FactureRepository factureRepo, DataSource ds, AuditService audit) {
        this.repo = repo;
        this.allocRepo = allocRepo;
        this.factureRepo = factureRepo;
        this.ds = ds;
        this.audit = audit;
    }

    public List<Paiement> findAll() {
        Map<Integer, String> numeros = factureRepo.findAll().stream()
                .collect(Collectors.toMap(Facture::getId, Facture::getNumero));
        Map<Integer, List<PaiementFacture>> parPaiement = allocRepo.findAll().stream()
                .collect(Collectors.groupingBy(PaiementFacture::getPaiementId));

        return repo.findAll().stream()
                .sorted(Comparator.comparing(Paiement::getId).reversed())
                .peek(p -> decorer(p, parPaiement.getOrDefault(p.getId(), List.of()), numeros))
                .toList();
    }

    public Paiement findById(int id) {
        Paiement p = repo.findById(id)
                .orElseThrow(() -> new AppException(404, "Paiement introuvable : " + id));
        Map<Integer, String> numeros = factureRepo.findAll().stream()
                .collect(Collectors.toMap(Facture::getId, Facture::getNumero));
        List<PaiementFacture> allocs = allocRepo.findAll().stream()
                .filter(a -> id == a.getPaiementId())
                .toList();
        decorer(p, allocs, numeros);
        return p;
    }

    public Paiement enregistrer(Map<String, Object> body, Integer userId) {
        String mode = texte(body, "modePaiement");
        if (mode == null) mode = texte(body, "mode");
        if (mode == null || !MODES.contains(mode))
            throw new AppException(400, "Mode invalide : " + MODES);
        final String modeFinal = mode;

        Map<Integer, BigDecimal> demandes = extraireAllocations(body);
        if (demandes.isEmpty()) throw new AppException(400, "Aucune facture à payer");

        BigDecimal total = demandes.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        if (body.get("allocations") != null && body.get("montant") != null
                && nombre(body.get("montant")).compareTo(total) != 0)
            throw new AppException(400, "Le montant doit égaler la somme des allocations");

        String notes = texte(body, "notes");
        if (notes == null) notes = texte(body, "reference");
        final String notesFinal = notes;

        Paiement saved;
        try (Connection conn = ds.getConnection()) {
            conn.setAutoCommit(false);
            try {
                Integer clientId = null;
                for (Map.Entry<Integer, BigDecimal> e : demandes.entrySet()) {
                    Facture f = factureRepo.findById(conn, e.getKey())
                            .orElseThrow(() -> new AppException(404, "Facture introuvable : " + e.getKey()));
                    if (!PAYABLES.contains(f.getStatut()))
                        throw new AppException(400, "Facture " + f.getNumero() + " non payable (statut "
                                + f.getStatut() + ")");
                    if (clientId == null) clientId = f.getClientId();
                    else if (!clientId.equals(f.getClientId()))
                        throw new AppException(400, "Toutes les factures doivent appartenir au même client");
                    if (e.getValue().compareTo(f.getResteAPayer()) > 0)
                        throw new AppException(400, "Facture " + f.getNumero() + " : reste à payer = "
                                + f.getResteAPayer());
                }

                Paiement p = new Paiement();
                p.setReference("T" + System.nanoTime());
                p.setClientId(clientId);
                p.setDatePaiement(LocalDate.now());
                p.setModePaiement(modeFinal);
                p.setMontant(total);
                p.setNotes(notesFinal);
                p.setCreatedAt(LocalDateTime.now());
                repo.save(conn, p);
                p.setReference(String.format("PAY-%d-%04d", LocalDate.now().getYear(), p.getId()));
                repo.save(conn, p);

                List<PaiementFacture> allocs = new ArrayList<>();
                for (Map.Entry<Integer, BigDecimal> e : demandes.entrySet()) {
                    if (appliquerSurFacture(conn, e.getKey(), e.getValue()) == 0)
                        throw new AppException(409, "Paiement refusé : la facture " + e.getKey()
                                + " a changé (reste insuffisant ou statut modifié)");
                    PaiementFacture pf = new PaiementFacture();
                    pf.setPaiementId(p.getId());
                    pf.setFactureId(e.getKey());
                    pf.setMontantAlloue(e.getValue());
                    pf.setCreatedAt(LocalDateTime.now());
                    allocRepo.save(conn, pf);
                    allocs.add(pf);
                }
                p.setAllocations(allocs);
                saved = p;
                conn.commit();
            } catch (RuntimeException | SQLException e) {
                rollbackQuietly(conn);
                if (e instanceof AppException ae) throw ae;
                throw new RepositoryException("Erreur SQL lors de l'enregistrement du paiement", e);
            } finally {
                resetAutoCommitQuietly(conn);
            }
        } catch (SQLException e) {
            throw new RepositoryException("Erreur connexion SQL", e);
        }

        audit.log(userId, "PAIEMENT", "PAIEMENT", saved.getId(),
                saved.getReference() + " : " + saved.getMontant() + " DH (" + saved.getModePaiement() + ")");
        return findById(saved.getId());
    }

    private Map<Integer, BigDecimal> extraireAllocations(Map<String, Object> body) {
        Map<Integer, BigDecimal> demandes = new LinkedHashMap<>();
        Object rawAllocations = body.get("allocations");
        if (rawAllocations instanceof List<?> liste) {
            for (Object o : liste) {
                if (!(o instanceof Map<?, ?> map)) {
                    throw new AppException(400, "Format d'allocation invalide");
                }
                ajouter(demandes, map.get("factureId"), map.get("montant"));
            }
        } else {
            ajouter(demandes, body.get("factureId"), body.get("montant"));
        }
        return demandes;
    }

    private int appliquerSurFacture(Connection conn, int factureId, BigDecimal montant) {
        String sql = "UPDATE facture SET montant_paye = montant_paye + ?, "
                + "statut = CASE WHEN montant_paye + ? >= total_ttc - COALESCE(montant_avoir, 0) THEN 'PAYEE' "
                + "WHEN date_echeance < CURRENT_DATE THEN 'EN_RETARD' ELSE 'PARTIELLEMENT_PAYEE' END, "
                + "updated_at = now() "
                + "WHERE id = ? AND statut IN ('VALIDEE', 'PARTIELLEMENT_PAYEE', 'EN_RETARD') "
                + "AND montant_paye + ? <= total_ttc - COALESCE(montant_avoir, 0)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBigDecimal(1, montant);
            ps.setBigDecimal(2, montant);
            ps.setInt(3, factureId);
            ps.setBigDecimal(4, montant);
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw new RepositoryException("Erreur de mise à jour de la facture", e);
        }
    }

    private void decorer(Paiement p, List<PaiementFacture> allocs, Map<Integer, String> numeros) {
        p.setAllocations(allocs);
        p.setFactures(allocs.stream()
                .map(a -> numeros.getOrDefault(a.getFactureId(), String.valueOf(a.getFactureId())))
                .collect(Collectors.joining(", ")));
    }

    private void ajouter(Map<Integer, BigDecimal> demandes, Object factureId, Object montant) {
        if (factureId == null) throw new AppException(400, "factureId obligatoire");
        BigDecimal m = nombre(montant);
        if (m.signum() <= 0) throw new AppException(400, "Le montant doit être positif");
        Integer id = Integer.valueOf(String.valueOf(factureId));
        if (demandes.containsKey(id)) throw new AppException(400, "Facture " + id + " en double");
        demandes.put(id, m);
    }

    private BigDecimal nombre(Object v) {
        if (v == null) throw new AppException(400, "montant obligatoire");
        try {
            return new BigDecimal(String.valueOf(v)).setScale(2, RoundingMode.HALF_UP);
        } catch (NumberFormatException e) {
            throw new AppException(400, "Montant invalide : " + v);
        }
    }

    private String texte(Map<String, Object> body, String cle) {
        Object v = body.get(cle);
        return (v == null || v.toString().isBlank()) ? null : v.toString().trim();
    }

    private void rollbackQuietly(Connection conn) {
        try {
            conn.rollback();
        } catch (SQLException ignored) {
        }
    }

    private void resetAutoCommitQuietly(Connection conn) {
        try {
            conn.setAutoCommit(true);
        } catch (SQLException ignored) {
        }
    }
}