package com.pme.service;

import com.pme.domain.Depense;
import com.pme.exception.AppException;
import com.pme.repository.DepenseRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public class DepenseService {

    private final DepenseRepository repo;
    private final AuditService audit;

    public DepenseService(DepenseRepository repo, AuditService audit) {
        this.repo = repo;
        this.audit = audit;
    }

    public List<Depense> findAll() {
        return repo.findAll();
    }

    public Depense findById(int id) {
        return repo.findById(id)
                .orElseThrow(() -> new AppException(404, "Depense introuvable : " + id));
    }

    public Depense create(Depense d, Integer userId) {
        preparer(d);
        d.setCreatedAt(LocalDateTime.now());
        repo.insert(d);
        tracer(userId, "CREATION", d);
        return d;
    }

    public Depense update(int id, Depense data, Integer userId) {
        Depense actuelle = findById(id);
        if ("ANNULEE".equals(actuelle.getStatut()))
            throw new AppException(400, "Une depense annulee ne peut pas etre modifiee");
        if (data.getStatut() == null || data.getStatut().isBlank()) data.setStatut(actuelle.getStatut());
        if (data.getDateDepense() == null) data.setDateDepense(actuelle.getDateDepense());
        preparer(data);
        data.setId(id);
        data.setNumero(actuelle.getNumero());
        data.setCreatedAt(actuelle.getCreatedAt());
        repo.update(data);
        tracer(userId, "MODIFICATION", data);
        return data;
    }

    // Suppression logique : la depense reste en base avec le statut ANNULEE
    public void delete(int id, Integer userId) {
        Depense d = findById(id);
        repo.annuler(id);
        tracer(userId, "SUPPRESSION", d);
    }

    // Valeurs par defaut, validations et calcul du TTC
    private void preparer(Depense d) {
        if (d.getMontantHt() == null || d.getMontantHt().signum() <= 0)
            throw new AppException(400, "Le montant HT doit etre superieur a 0");
        if (d.getMontantTva() == null) d.setMontantTva(BigDecimal.ZERO);
        if (d.getMontantTva().signum() < 0)
            throw new AppException(400, "La TVA ne peut pas etre negative");
        d.setMontantTtc(d.getMontantHt().add(d.getMontantTva()));
        if (d.getCategorie() == null || d.getCategorie().isBlank())
            throw new AppException(400, "La categorie est obligatoire");
        if (d.getDateDepense() == null) d.setDateDepense(LocalDate.now());
        if (d.getStatut() == null || d.getStatut().isBlank()) d.setStatut("EN_ATTENTE");
        if (!List.of("EN_ATTENTE", "PAYEE", "ANNULEE").contains(d.getStatut()))
            throw new AppException(400, "Statut invalide : EN_ATTENTE, PAYEE ou ANNULEE");
        if (d.getFournisseurId() != null && !repo.fournisseurExiste(d.getFournisseurId()))
            throw new AppException(400, "Fournisseur introuvable : " + d.getFournisseurId());
        if (d.getFactureId() != null && !repo.factureExiste(d.getFactureId()))
            throw new AppException(400, "Facture introuvable : " + d.getFactureId());
    }

    private void tracer(Integer userId, String action, Depense d) {
        audit.log(userId, action, "DEPENSE", d.getId(), d.getNumero() + " " + d.getMontantTtc());
    }
}
