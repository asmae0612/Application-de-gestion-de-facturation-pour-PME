package com.pme.service;

import com.pme.domain.Facture;
import com.pme.domain.FactureLigne;
import com.pme.exception.AppException;
import com.pme.orm.Transaction;
import com.pme.repository.FactureLigneRepository;
import com.pme.repository.FactureRepository;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;

public class FactureLigneService {

    private static final BigDecimal CENT = new BigDecimal("100");

    private final FactureRepository factureRepo;
    private final FactureLigneRepository ligneRepo;
    private final DataSource ds;
    private final AuditService auditService;

    public FactureLigneService(FactureRepository factureRepo, FactureLigneRepository ligneRepo,
                               DataSource ds, AuditService auditService) {
        this.factureRepo = factureRepo;
        this.ligneRepo = ligneRepo;
        this.ds = ds;
        this.auditService = auditService;
    }

    // ---------- Lecture ----------

    public List<FactureLigne> findByFacture(int factureId) {
        factureRepo.findById(factureId)
                .orElseThrow(() -> new AppException(404, "Facture introuvable : " + factureId));
        return ligneRepo.findByFacture(factureId);
    }

    // ---------- Ajout ----------

    public Facture ajouter(int factureId, FactureLigne data, Integer userId) {
        verifier(data);

        Transaction.run(ds, conn -> {
            Facture f = brouillon(conn, factureId);
            List<FactureLigne> lignes = new ArrayList<>(ligneRepo.findByFacture(factureId));

            data.setId(null);
            data.setFactureId(factureId);
            calculer(data);
            ligneRepo.save(conn, data);

            lignes.add(data);
            recalculer(conn, f, lignes);
            return f;
        });

        audit(userId, "AJOUT_LIGNE", factureId, "Ligne ajoutee : " + data.getDesignation());
        return charger(factureId);
    }

    // ---------- Modification ----------

    public Facture modifier(int factureId, int ligneId, FactureLigne data, Integer userId) {
        Transaction.run(ds, conn -> {
            Facture f = brouillon(conn, factureId);
            FactureLigne l = trouver(conn, factureId, ligneId);

            if (data.getDesignation() != null && !data.getDesignation().isBlank()) l.setDesignation(data.getDesignation());
            if (data.getQuantite() != null) l.setQuantite(data.getQuantite());
            if (data.getPrixUnitaire() != null) l.setPrixUnitaire(data.getPrixUnitaire());
            if (data.getRemise() != null) l.setRemise(data.getRemise());
            if (data.getTauxTva() != null) l.setTauxTva(data.getTauxTva());

            verifier(l);
            calculer(l);
            ligneRepo.save(conn, l);

            List<FactureLigne> lignes = ligneRepo.findByFacture(factureId).stream()
                    .map(x -> x.getId().equals(l.getId()) ? l : x)
                    .toList();
            recalculer(conn, f, lignes);
            return f;
        });

        audit(userId, "MODIF_LIGNE", factureId, "Ligne " + ligneId + " modifiee");
        return charger(factureId);
    }

    // ---------- Suppression ----------

    public Facture supprimer(int factureId, int ligneId, Integer userId) {
        Transaction.run(ds, conn -> {
            Facture f = brouillon(conn, factureId);
            trouver(conn, factureId, ligneId);

            List<FactureLigne> restantes = ligneRepo.findByFacture(factureId).stream()
                    .filter(x -> !x.getId().equals(ligneId))
                    .toList();
            if (restantes.isEmpty())
                throw new AppException(400, "Une facture doit garder au moins une ligne");

            ligneRepo.supprimer(conn, ligneId);
            recalculer(conn, f, restantes);
            return f;
        });

        audit(userId, "SUPPR_LIGNE", factureId, "Ligne " + ligneId + " supprimee");
        return charger(factureId);
    }

    // ---------- Méthodes privées ----------

    // La facture doit exister ET être encore BROUILLON (sinon elle est verrouillée)
    private Facture brouillon(Connection conn, int factureId) {
        Facture f = factureRepo.findById(conn, factureId)
                .orElseThrow(() -> new AppException(404, "Facture introuvable : " + factureId));
        if (!"BROUILLON".equals(f.getStatut()))
            throw new AppException(409, "Facture " + f.getStatut() + " : ses lignes ne sont plus modifiables");
        return f;
    }

    private FactureLigne trouver(Connection conn, int factureId, int ligneId) {
        return ligneRepo.findById(conn, ligneId)
                .filter(l -> l.getFactureId() != null && l.getFactureId() == factureId)
                .orElseThrow(() -> new AppException(404, "Ligne introuvable : " + ligneId));
    }

    private void verifier(FactureLigne l) {
        if (l.getDesignation() == null || l.getDesignation().isBlank())
            throw new AppException(400, "designation obligatoire");
        if (l.getQuantite() == null || l.getQuantite() <= 0)
            throw new AppException(400, "La quantité doit être positive");
        if (l.getPrixUnitaire() == null || l.getPrixUnitaire().signum() < 0)
            throw new AppException(400, "prixUnitaire obligatoire (>= 0)");
        if (l.getTauxTva() == null) throw new AppException(400, "tauxTva obligatoire");
        if (l.getRemise() == null) l.setRemise(BigDecimal.ZERO);
        if (l.getRemise().signum() < 0 || l.getRemise().compareTo(CENT) > 0)
            throw new AppException(400, "La remise doit être entre 0 et 100 %");
    }

    // total HT de la ligne = prix x quantité x (1 - remise %)
    private void calculer(FactureLigne l) {
        BigDecimal ligneHt = l.getPrixUnitaire()
                .multiply(BigDecimal.valueOf(l.getQuantite()))
                .multiply(CENT.subtract(l.getRemise()))
                .divide(CENT, 2, RoundingMode.HALF_UP);
        l.setTotalHt(ligneHt);
    }

    private void recalculer(Connection conn, Facture f, List<FactureLigne> lignes) {
        BigDecimal ht = BigDecimal.ZERO;
        BigDecimal tva = BigDecimal.ZERO;
        for (FactureLigne l : lignes) {
            ht = ht.add(l.getTotalHt());
            tva = tva.add(l.getTotalHt().multiply(l.getTauxTva()).divide(CENT, 2, RoundingMode.HALF_UP));
        }
        f.setMontantHt(ht);
        f.setMontantTva(tva);
        f.setMontantTtc(ht.add(tva));
        f.setLignes(lignes);
        factureRepo.save(conn, f);
    }

    private Facture charger(int factureId) {
        Facture f = factureRepo.findById(factureId)
                .orElseThrow(() -> new AppException(404, "Facture introuvable : " + factureId));
        f.setLignes(ligneRepo.findByFacture(factureId));
        return f;
    }

    private void audit(Integer userId, String action, Integer id, String message) {
        if (auditService != null) auditService.log(userId, action, "FACTURE", id, message);
    }
}