package com.pme.service;

import com.pme.domain.Categorie;
import com.pme.exception.AppException;
import com.pme.repository.CategorieRepository;

import java.util.List;

public class CategorieService {

    private final CategorieRepository categorieRepo;
    private final AuditService auditService;

    public CategorieService(CategorieRepository categorieRepo, AuditService auditService) {
        this.categorieRepo = categorieRepo;
        this.auditService = auditService;
    }

    // ---------- Lecture ----------

    public List<Categorie> findAll(boolean activesSeulement) {
        return activesSeulement ? categorieRepo.findActives() : categorieRepo.findAll();
    }

    public Categorie findById(int id) {
        return categorieRepo.findById(id)
                .orElseThrow(() -> new AppException(404, "Catégorie introuvable : " + id));
    }

    public List<Categorie> findByType(String type) {
        if (type == null || type.isBlank()) {
            throw new AppException(400, "Le type de catégorie est obligatoire");
        }
        return categorieRepo.findByType(type.trim());
    }

    // ---------- Création ----------

    public Categorie create(Categorie data, Integer userId) {
        valider(data);

        Categorie c = new Categorie();
        c.setId(null);
        c.setNom(data.getNom().trim());
        c.setDescription(data.getDescription() != null ? data.getDescription().trim() : null);
        c.setType(data.getType() != null && !data.getType().isBlank() ? data.getType().trim() : null);
        c.setActif(data.getActif() != null ? data.getActif() : Boolean.TRUE);

        Categorie saved = categorieRepo.save(c);

        if (auditService != null) {
            auditService.log(userId, "CREATE", "CATEGORIE", saved.getId(),
                    "Création catégorie " + saved.getNom());
        }
        return saved;
    }

    // ---------- Modification ----------

    public Categorie update(int id, Categorie data, Integer userId) {
        Categorie existante = findById(id);
        valider(data);

        existante.setNom(data.getNom().trim());
        if (data.getDescription() != null) {
            existante.setDescription(data.getDescription().trim());
        }
        if (data.getType() != null) {
            existante.setType(data.getType().isBlank() ? null : data.getType().trim());
        }
        if (data.getActif() != null) {
            existante.setActif(data.getActif());
        }

        Categorie updated = categorieRepo.save(existante);

        if (auditService != null) {
            auditService.log(userId, "UPDATE", "CATEGORIE", updated.getId(),
                    "Mise à jour catégorie " + updated.getNom());
        }
        return updated;
    }

    // ---------- Suppression ----------

    public void delete(int id, Integer userId) {
        Categorie existante = findById(id);
        categorieRepo.deleteById(id);

        if (auditService != null) {
            auditService.log(userId, "DELETE", "CATEGORIE", id,
                    "Suppression catégorie " + existante.getNom());
        }
    }

    // ---------- Méthodes privées ----------

    private void valider(Categorie c) {
        if (c == null || c.getNom() == null || c.getNom().isBlank()) {
            throw new AppException(400, "Le nom de la catégorie est obligatoire");
        }
        if (c.getNom().trim().length() > 100) {
            throw new AppException(400, "Le nom ne doit pas dépasser 100 caractères");
        }
        if (c.getType() != null && c.getType().trim().length() > 20) {
            throw new AppException(400, "Le type ne doit pas dépasser 20 caractères");
        }
    }
}