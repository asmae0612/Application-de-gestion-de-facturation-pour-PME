package com.pme.service;

import com.pme.domain.Categorie;
import com.pme.exception.AppException;
import com.pme.repository.CategorieRepository;

import java.util.List;
import java.util.Set;

public class CategorieService {

    private static final Set<String> TYPES_VALIDES = Set.of("PRODUIT", "SERVICE", "MIXTE");

    private final CategorieRepository repo;
    private final AuditService auditService;

    public CategorieService(CategorieRepository repo, AuditService auditService) {
        this.repo = repo;
        this.auditService = auditService;
    }

    public List<Categorie> findAll(boolean activesSeulement) {
        return repo.findAll(null, activesSeulement ? Boolean.TRUE : null);
    }

    public List<Categorie> findAll(String type, Boolean activesSeulement) {
        String normalise = (type == null || type.isBlank()) ? null : normaliserType(type);
        return repo.findAll(normalise, activesSeulement);
    }

    public List<Categorie> findByType(String type) {
        return repo.findAll(normaliserType(type), null);
    }

    public Categorie findById(int id) {
        return repo.findById(id)
                .orElseThrow(() -> new AppException(404, "Categorie introuvable : " + id));
    }

    public Categorie create(Categorie data, Integer userId) {
        if (data == null || data.getNom() == null || data.getNom().isBlank()) {
            throw new AppException(400, "Le nom de la categorie est obligatoire");
        }

        Categorie c = new Categorie();
        c.setNom(data.getNom().trim());
        c.setDescription(data.getDescription() != null ? data.getDescription().trim() : null);
        c.setType(normaliserType(data.getType()));
        c.setActif(data.getActif() == null || data.getActif());

        Categorie saved = repo.save(c);
        auditService.log(userId, "CREATE", "CATEGORIE", saved.getId(), "Creation categorie " + saved.getNom());
        return saved;
    }

    public Categorie update(int id, Categorie data, Integer userId) {
        Categorie existing = findById(id);

        if (data.getNom() != null && !data.getNom().isBlank()) {
            existing.setNom(data.getNom().trim());
        }
        if (data.getDescription() != null) {
            existing.setDescription(data.getDescription().trim());
        }
        if (data.getType() != null && !data.getType().isBlank()) {
            existing.setType(normaliserType(data.getType()));
        }
        if (data.getActif() != null) {
            existing.setActif(data.getActif());
        }

        Categorie saved = repo.save(existing);
        auditService.log(userId, "UPDATE", "CATEGORIE", saved.getId(), "Mise a jour categorie " + saved.getNom());
        return saved;
    }

    public void delete(int id, Integer userId) {
        Categorie existing = findById(id);
        existing.setActif(false);
        repo.save(existing);
        auditService.log(userId, "DEACTIVATE", "CATEGORIE", id, "Desactivation categorie " + existing.getNom());
    }

    private String normaliserType(String type) {
        String upper = type.trim().toUpperCase();
        if (!TYPES_VALIDES.contains(upper)) {
            throw new AppException(400, "Type de categorie invalide : " + type);
        }
        return upper;
    }
}