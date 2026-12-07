package com.pme.service;

import com.pme.domain.Service;
import com.pme.exception.AppException;
import com.pme.repository.CategorieRepository;
import com.pme.repository.ServiceRepository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public class ServiceService {

    private final ServiceRepository serviceRepo;
    private final CategorieRepository categorieRepo;
    private final AuditService auditService;

    public ServiceService(ServiceRepository serviceRepo,
                          CategorieRepository categorieRepo,
                          AuditService auditService) {
        this.serviceRepo = serviceRepo;
        this.categorieRepo = categorieRepo;
        this.auditService = auditService;
    }

    public List<Service> findAll(boolean actifsSeulement) {
        return actifsSeulement ? serviceRepo.findActifs() : serviceRepo.findAll();
    }

    public Service findById(int id) {
        return serviceRepo.findById(id)
                .orElseThrow(() -> new AppException(404, "Service introuvable : " + id));
    }

    public List<Service> findByCategorie(int categorieId) {
        categorieRepo.findById(categorieId)
                .orElseThrow(() -> new AppException(404, "Categorie introuvable : " + categorieId));
        return serviceRepo.findByCategorie(categorieId);
    }

    public Service create(Service data, Integer userId) {
        valider(data);
        verifierCategorieSiPresente(data.getCategorieId());

        LocalDateTime now = LocalDateTime.now();
        Service s = new Service();
        s.setId(null);
        s.setCode(data.getCode() != null && !data.getCode().isBlank() ? data.getCode().trim() : null);
        s.setDesignation(data.getDesignation().trim());
        s.setDescription(data.getDescription() != null ? data.getDescription().trim() : null);
        s.setCategorieId(data.getCategorieId());
        s.setTarif(data.getTarif() != null ? data.getTarif() : BigDecimal.ZERO);
        s.setModaliteFacturation(data.getModaliteFacturation() != null && !data.getModaliteFacturation().isBlank()
                ? data.getModaliteFacturation().trim()
                : null);
        s.setTauxTva(data.getTauxTva() != null ? data.getTauxTva() : new BigDecimal("20"));
        s.setActif(data.getActif() != null ? data.getActif() : Boolean.TRUE);
        s.setCreatedAt(now);
        s.setUpdatedAt(now);

        Service saved = serviceRepo.save(s);

        if (auditService != null) {
            auditService.log(userId, "CREATE", "SERVICE", saved.getId(),
                    "Creation service " + saved.getDesignation());
        }
        return saved;
    }

    public Service update(int id, Service data, Integer userId) {
        Service existant = findById(id);
        valider(data);
        verifierCategorieSiPresente(data.getCategorieId());

        if (data.getCode() != null) {
            existant.setCode(data.getCode().isBlank() ? null : data.getCode().trim());
        }
        existant.setDesignation(data.getDesignation().trim());
        if (data.getDescription() != null) {
            existant.setDescription(data.getDescription().trim());
        }
        if (data.getCategorieId() != null) {
            existant.setCategorieId(data.getCategorieId());
        }
        if (data.getTarif() != null) {
            existant.setTarif(data.getTarif());
        }
        if (data.getModaliteFacturation() != null) {
            existant.setModaliteFacturation(data.getModaliteFacturation().isBlank()
                    ? null
                    : data.getModaliteFacturation().trim());
        }
        if (data.getTauxTva() != null) {
            existant.setTauxTva(data.getTauxTva());
        }
        if (data.getActif() != null) {
            existant.setActif(data.getActif());
        }
        existant.setUpdatedAt(LocalDateTime.now());

        Service updated = serviceRepo.save(existant);

        if (auditService != null) {
            auditService.log(userId, "UPDATE", "SERVICE", updated.getId(),
                    "Mise a jour service " + updated.getDesignation());
        }
        return updated;
    }

    public void delete(int id, Integer userId) {
        Service existant = findById(id);
        serviceRepo.deleteById(id);

        if (auditService != null) {
            auditService.log(userId, "DELETE", "SERVICE", id,
                    "Suppression service " + existant.getDesignation());
        }
    }

    private void valider(Service s) {
        if (s == null || s.getDesignation() == null || s.getDesignation().isBlank()) {
            throw new AppException(400, "La designation du service est obligatoire");
        }
        if (s.getDesignation().trim().length() > 150) {
            throw new AppException(400, "La designation ne doit pas depasser 150 caracteres");
        }
        if (s.getCode() != null && s.getCode().trim().length() > 30) {
            throw new AppException(400, "Le code ne doit pas depasser 30 caracteres");
        }
        if (s.getTarif() != null && s.getTarif().compareTo(BigDecimal.ZERO) < 0) {
            throw new AppException(400, "Le tarif doit etre positif ou nul");
        }
        if (s.getTauxTva() != null && s.getTauxTva().compareTo(BigDecimal.ZERO) < 0) {
            throw new AppException(400, "Le taux de TVA ne peut pas etre negatif");
        }
    }

    private void verifierCategorieSiPresente(Integer categorieId) {
        if (categorieId != null) {
            categorieRepo.findById(categorieId)
                    .orElseThrow(() -> new AppException(404, "Categorie introuvable : " + categorieId));
        }
    }
}