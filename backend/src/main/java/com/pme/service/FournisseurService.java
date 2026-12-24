package com.pme.service;

import com.pme.domain.Fournisseur;
import com.pme.exception.AppException;
import com.pme.repository.FournisseurRepository;

import java.time.LocalDateTime;
import java.util.List;

public class FournisseurService {

    private final FournisseurRepository repo;
    private final AuditService audit;

    public FournisseurService(FournisseurRepository repo, AuditService audit) {
        this.repo = repo;
        this.audit = audit;
    }

    public List<Fournisseur> findAll() {
        return repo.findAll();
    }

    public Fournisseur findById(int id) {
        return repo.findById(id)
                .orElseThrow(() -> new AppException(404, "Fournisseur introuvable : " + id));
    }

    public Fournisseur create(Fournisseur f, Integer userId) {
        verifier(f);
        f.setActif(true);
        if (f.getPays() == null || f.getPays().isBlank()) f.setPays("Maroc");
        f.setCreatedAt(LocalDateTime.now());
        repo.insert(f);
        tracer(userId, "CREATION", f);
        return f;
    }

    public Fournisseur update(int id, Fournisseur data, Integer userId) {
        verifier(data);
        Fournisseur f = findById(id);
        f.setNom(data.getNom());
        f.setEmail(data.getEmail());
        f.setTelephone(data.getTelephone());
        f.setAdresse(data.getAdresse());
        f.setVille(data.getVille());
        if (data.getPays() != null && !data.getPays().isBlank()) f.setPays(data.getPays());
        f.setIce(data.getIce());
        if (data.getActif() != null) f.setActif(data.getActif());
        repo.update(f);
        tracer(userId, "MODIFICATION", f);
        return f;
    }

    public void deactivate(int id, Integer userId) {
        Fournisseur f = findById(id);
        repo.deactivate(id);
        tracer(userId, "DESACTIVATION", f);
    }

    private void tracer(Integer userId, String action, Fournisseur f) {
        audit.log(userId, action, "FOURNISSEUR", f.getId(), f.getCode() + " " + f.getNom());
    }

    private void verifier(Fournisseur f) {
        if (f.getNom() == null || f.getNom().isBlank())
            throw new AppException(400, "Le nom est obligatoire");
    }
}
