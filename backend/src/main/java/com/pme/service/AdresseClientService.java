package com.pme.service;

import com.pme.domain.AdresseClient;
import com.pme.exception.AppException;
import com.pme.repository.AdresseClientRepository;
import com.pme.repository.ClientRepository;

import java.util.List;

public class AdresseClientService {

    private final AdresseClientRepository adresseRepo;
    private final ClientRepository clientRepo;
    private final AuditService auditService;

    public AdresseClientService(AdresseClientRepository adresseRepo,
                                ClientRepository clientRepo,
                                AuditService auditService) {
        this.adresseRepo = adresseRepo;
        this.clientRepo = clientRepo;
        this.auditService = auditService;
    }

    public List<AdresseClient> findByClientId(int clientId) {
        verifierClientExiste(clientId);
        return adresseRepo.findByClientId(clientId);
    }

    public AdresseClient create(int clientId, AdresseClient data, Integer userId) {
        verifierClientExiste(clientId);
        if (data == null || data.getRue() == null || data.getRue().isBlank()) {
            throw new AppException(400, "La rue est obligatoire");
        }
        data.setClientId(clientId);
        AdresseClient saved = adresseRepo.save(data);
        if (auditService != null) {
            auditService.log(userId, "CREATION", "ADRESSE_CLIENT", saved.getId(),
                    "Adresse ajoutée au client #" + clientId);
        }
        return saved;
    }

    public void delete(int clientId, int adresseId, Integer userId) {
        verifierClientExiste(clientId);
        adresseRepo.deleteById(adresseId);
        if (auditService != null) {
            auditService.log(userId, "SUPPRESSION", "ADRESSE_CLIENT", adresseId,
                    "Adresse supprimée du client #" + clientId);
        }
    }

    private void verifierClientExiste(int clientId) {
        clientRepo.findById(clientId)
                .orElseThrow(() -> new AppException(404, "Client introuvable : " + clientId));
    }
}