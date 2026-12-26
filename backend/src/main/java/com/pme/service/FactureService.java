package com.pme.service;

import com.pme.domain.Commande;
import com.pme.domain.CommandeLigne;
import com.pme.domain.Facture;
import com.pme.domain.FactureLigne;
import com.pme.exception.AppException;
import com.pme.exception.RepositoryException;
import com.pme.repository.CommandeLigneRepository;
import com.pme.repository.CommandeRepository;
import com.pme.repository.FactureLigneRepository;
import com.pme.repository.FactureRepository;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class FactureService {

    private final FactureRepository factureRepo;
    private final FactureLigneRepository ligneRepo;
    private final CommandeRepository commandeRepo;
    private final CommandeLigneRepository commandeLigneRepo;
    private final DataSource ds;
    private final AuditService auditService;

    public FactureService(FactureRepository factureRepo, FactureLigneRepository ligneRepo,
                          CommandeRepository commandeRepo, CommandeLigneRepository commandeLigneRepo,
                          DataSource ds, AuditService auditService) {
        this.factureRepo = factureRepo;
        this.ligneRepo = ligneRepo;
        this.commandeRepo = commandeRepo;
        this.commandeLigneRepo = commandeLigneRepo;
        this.ds = ds;
        this.auditService = auditService;
    }

    public List<Facture> findAll(String statut, Integer clientId) {
        synchroniserRetards();
        List<Facture> res = (statut != null && !statut.isBlank())
                ? factureRepo.findByStatut(statut)
                : factureRepo.findAll();
        return res.stream()
                .filter(f -> clientId == null || clientId.equals(f.getClientId()))
                .sorted(Comparator.comparing(Facture::getId).reversed())
                .toList();
    }

    public Facture findById(int id) {
        Facture f = factureRepo.findById(id)
                .orElseThrow(() -> new AppException(404, "Facture introuvable : " + id));
        f.setLignes(ligneRepo.findByFacture(id));
        return f;
    }

    public List<Facture> creances() {
        synchroniserRetards();
        return factureRepo.findCreances();
    }

    public Facture creerDepuisCommande(int commandeId, int delaiJours, Integer userId) {
        if (delaiJours < 0) throw new AppException(400, "Le délai de paiement doit être positif");

        Facture created;
        try (Connection conn = ds.getConnection()) {
            conn.setAutoCommit(false);
            try {
                Commande cmd = commandeRepo.findById(conn, commandeId)
                        .orElseThrow(() -> new AppException(404, "Commande introuvable : " + commandeId));

                if (!"LIVREE".equals(cmd.getEtat()))
                    throw new AppException(400, "Seule une commande LIVREE peut être facturée (état actuel : " + cmd.getEtat() + ")");
                if (factureRepo.findActiveByCommande(conn, commandeId).isPresent())
                    throw new AppException(409, "Cette commande a déjà une facture");

                List<CommandeLigne> lignesCommande = commandeLigneRepo.findByCommande(conn, commandeId);
                if (lignesCommande.isEmpty())
                    throw new AppException(400, "La commande n'a aucune ligne");

                Facture f = new Facture();
                f.setNumero("T" + System.nanoTime());
                f.setCommandeId(commandeId);
                f.setClientId(cmd.getClientId());
                f.setDateEmission(LocalDate.now());
                f.setDateEcheance(LocalDate.now().plusDays(delaiJours));
                f.setStatut("BROUILLON");
                factureRepo.save(conn, f);
                f.setNumero(String.format("FAC-%d-%04d", LocalDate.now().getYear(), f.getId()));

                appliquerLignes(conn, f, lignesCommande);
                factureRepo.save(conn, f);
                created = f;
                conn.commit();
            } catch (RuntimeException | SQLException e) {
                conn.rollback();
                if (e instanceof AppException ae) throw ae;
                throw new AppException(500, "Erreur SQL création facture");
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new AppException(500, "Erreur connexion SQL");
        }

        audit(userId, "CREATE", created.getId(),
                "Creation facture " + created.getNumero() + " depuis commande " + commandeId);
        return created;
    }

    public Facture valider(int id, Integer userId) {
        Facture validated;
        try (Connection conn = ds.getConnection()) {
            conn.setAutoCommit(false);
            try {
                Facture f = factureRepo.findById(conn, id)
                        .orElseThrow(() -> new AppException(404, "Facture introuvable : " + id));

                if (!"BROUILLON".equals(f.getStatut()))
                    throw new AppException(409, "Facture déjà validée");
                if (f.getMontantTtc() == null || f.getMontantTtc().signum() <= 0)
                    throw new AppException(400, "Facture vide (total = 0)");

                f.setStatut("VALIDEE");
                appliquerCredit(conn, f);
                factureRepo.save(conn, f);

                Commande cmd = commandeRepo.findById(conn, f.getCommandeId()).orElse(null);
                if (cmd != null && "LIVREE".equals(cmd.getEtat())) {
                    cmd.setEtat("FACTUREE");
                    cmd.setUpdatedAt(LocalDateTime.now());
                    commandeRepo.save(conn, cmd);
                }
                validated = f;
                conn.commit();
            } catch (RuntimeException | SQLException e) {
                conn.rollback();
                if (e instanceof AppException ae) throw ae;
                throw new AppException(500, "Erreur SQL validation facture");
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new AppException(500, "Erreur connexion SQL");
        }

        audit(userId, "VALIDER", id, "Validation facture " + validated.getNumero() + " (verrouillée)");
        return findById(id);
    }

    private void appliquerLignes(Connection conn, Facture f, List<CommandeLigne> lignesCommande) throws SQLException {
        BigDecimal cent = new BigDecimal("100");
        BigDecimal ht = BigDecimal.ZERO;
        BigDecimal tva = BigDecimal.ZERO;
        List<FactureLigne> enregistrees = new ArrayList<>();

        for (CommandeLigne cl : lignesCommande) {
            FactureLigne l = new FactureLigne();
            l.setFactureId(f.getId());
            l.setProduitId(cl.getProduitId());
            l.setServiceId(cl.getServiceId());
            l.setDesignation(cl.getDesignation());

            int qte = (cl.getQuantiteLivree() != null && cl.getQuantiteLivree() > 0)
                    ? cl.getQuantiteLivree() : cl.getQuantiteCommandee();
            BigDecimal remise = cl.getRemise() != null ? cl.getRemise() : BigDecimal.ZERO;

            l.setQuantite(qte);
            l.setPrixUnitaire(cl.getPrixUnitaire());
            l.setRemise(remise);
            l.setTauxTva(cl.getTauxTva());

            BigDecimal ligneHt = cl.getPrixUnitaire()
                    .multiply(BigDecimal.valueOf(qte))
                    .multiply(cent.subtract(remise))
                    .divide(cent, 2, RoundingMode.HALF_UP);
            l.setTotalHt(ligneHt);
            ligneRepo.save(conn, l);

            ht = ht.add(ligneHt);
            tva = tva.add(ligneHt.multiply(cl.getTauxTva()).divide(cent, 2, RoundingMode.HALF_UP));
            enregistrees.add(l);
        }
        f.setMontantHt(ht);
        f.setMontantTva(tva);
        f.setMontantTtc(ht.add(tva));
        f.setLignes(enregistrees);
    }

    // Déduit le crédit du client de la facture validée
    private void appliquerCredit(Connection conn, Facture f) throws SQLException {
        BigDecimal credit = BigDecimal.ZERO;
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT solde_credit FROM client WHERE id = ? FOR UPDATE")) {
            ps.setInt(1, f.getClientId());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) credit = rs.getBigDecimal(1);
            }
        }
        BigDecimal utilise = credit.min(f.getMontantTtc());
        if (utilise.signum() <= 0) return;

        f.setMontantPaye(utilise);
        f.setStatut(utilise.compareTo(f.getMontantTtc()) == 0 ? "PAYEE" : "PARTIELLEMENT_PAYEE");
        executer(conn, "UPDATE client SET solde_credit = solde_credit - ? WHERE id = ?",
                utilise, f.getClientId());
    }

    // Avoir sur une facture payée : le montant va au crédit du client
    public Facture creerAvoir(int factureId, BigDecimal montantHt, Integer userId) {
        if (montantHt == null || montantHt.signum() <= 0) {
            throw new AppException(400, "Montant HT invalide");
        }
        int avoirId;
        BigDecimal ttc;
        try (Connection conn = ds.getConnection()) {
            conn.setAutoCommit(false);
            try {
                executer(conn, "UPDATE facture SET updated_at = NOW() WHERE id = ?", factureId); // verrou
                Facture f = factureRepo.findById(conn, factureId)
                        .orElseThrow(() -> new AppException(404, "Facture introuvable"));
                if ("AVOIR".equals(f.getType()) || !"PAYEE".equals(f.getStatut())) {
                    throw new AppException(409, "La facture doit être payée");
                }
                ttc = montantHt.multiply(f.getMontantTtc())
                        .divide(f.getMontantHt(), 2, RoundingMode.HALF_UP);
                if (ttc.compareTo(f.getMontantTtc().subtract(f.getMontantAvoir())) > 0) {
                    throw new AppException(400, "L'avoir dépasse le montant de la facture");
                }
                BigDecimal tva = ttc.subtract(montantHt);

                try (PreparedStatement ps = conn.prepareStatement("""
                        INSERT INTO facture (numero, client_id, date_emission, statut, total_ht, total_tva,
                                             total_ttc, type, facture_origine_id)
                        VALUES (?, ?, CURRENT_DATE, 'AVOIR_EMIS', ?, ?, ?, 'AVOIR', ?) RETURNING id
                        """)) {
                    ps.setString(1, "T" + System.nanoTime());
                    ps.setInt(2, f.getClientId());
                    ps.setBigDecimal(3, montantHt);
                    ps.setBigDecimal(4, tva);
                    ps.setBigDecimal(5, ttc);
                    ps.setInt(6, factureId);
                    try (ResultSet rs = ps.executeQuery()) {
                        rs.next();
                        avoirId = rs.getInt(1);
                    }
                }
                executer(conn, "UPDATE facture SET numero = ? WHERE id = ?",
                        String.format("AVR-%d-%04d", java.time.LocalDate.now().getYear(), avoirId), avoirId);
                executer(conn, """
                        INSERT INTO facture_ligne (facture_id, designation, quantite, prix_unitaire,
                                                   remise, taux_tva, total_ht)
                        VALUES (?, 'Avoir - crédit client', 1, ?, 0, ?, ?)
                        """, avoirId, montantHt,
                        tva.multiply(new BigDecimal("100")).divide(montantHt, 2, RoundingMode.HALF_UP),
                        montantHt);
                executer(conn, "UPDATE facture SET montant_avoir = montant_avoir + ? WHERE id = ?",
                        ttc, factureId);
                executer(conn, "UPDATE client SET solde_credit = solde_credit + ? WHERE id = ?",
                        ttc, f.getClientId());
                conn.commit();
            } catch (SQLException | RuntimeException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            e.printStackTrace();
            throw new AppException(500, "Erreur création avoir");
        }
        auditService.log(userId, "CREATION", "AVOIR", avoirId, "Crédit client : " + ttc);
        return findById(avoirId);
    }

    private void executer(Connection conn, String sql, Object... valeurs) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 0; i < valeurs.length; i++) {
                ps.setObject(i + 1, valeurs[i]);
            }
            ps.executeUpdate();
        }
    }

    // Résumé du crédit et des avoirs d'une facture, pour l'e-mail
    public String messageCredit(Facture f) {
        String sql = """
                SELECT ? - COALESCE((SELECT SUM(montant_alloue) FROM paiement_facture
                                     WHERE facture_id = ?), 0) AS utilise,
                       solde_credit
                FROM client WHERE id = ?
                """;
        try (Connection conn = ds.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBigDecimal(1, f.getMontantPaye());
            ps.setInt(2, f.getId());
            ps.setInt(3, f.getClientId());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return "";
                BigDecimal utilise = rs.getBigDecimal("utilise");
                BigDecimal avoir = f.getMontantAvoir();
                StringBuilder texte = new StringBuilder();
                if (utilise.signum() > 0) {
                    texte.append("  - Réglé avec votre crédit client : ").append(utilise).append(" DH\n");
                }
                if (avoir != null && avoir.signum() > 0) {
                    texte.append("  - Avoir établi sur cette facture : ").append(avoir).append(" DH\n");
                }
                if (texte.length() == 0) return "";
                return texte.append("  - Votre crédit disponible à ce jour : ")
                        .append(rs.getBigDecimal("solde_credit")).append(" DH\n").toString();
            }
        } catch (SQLException e) {
            throw new AppException(500, "Erreur SQL crédit client");
        }
    }

    public int synchroniserRetards() {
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
                audit(null, "RETARD", rs.getInt("id"),
                        "Facture " + rs.getString("numero") + " passée EN_RETARD");
                total++;
            }
            return total;
        } catch (SQLException e) {
            throw new RepositoryException("Erreur de mise à jour des retards", e);
        }
    }

    private void audit(Integer userId, String action, Integer id, String message) {
        if (auditService != null) auditService.log(userId, action, "FACTURE", id, message);
    }
}