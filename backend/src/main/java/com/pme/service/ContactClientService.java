package com.pme.service;

import com.pme.domain.Client;
import com.pme.domain.ContactClient;
import com.pme.exception.AppException;
import com.pme.orm.Transaction;
import com.pme.repository.ClientRepository;
import com.pme.repository.ContactClientRepository;

import javax.sql.DataSource;
import java.util.List;

public class ContactClientService {

    private final ContactClientRepository contactRepo;
    private final ClientRepository clientRepo;
    private final DataSource ds;
    private final AuditService auditService;

    public ContactClientService(ContactClientRepository contactRepo, ClientRepository clientRepo,
                                DataSource ds, AuditService auditService) {
        this.contactRepo = contactRepo;
        this.clientRepo = clientRepo;
        this.ds = ds;
        this.auditService = auditService;
    }

    // ---------- Lecture ----------

    public List<ContactClient> findByClientId(int clientId) {
        verifierClientExiste(clientId);
        return contactRepo.findByClientId(clientId);
    }

    public ContactClient findById(int clientId, int contactId) {
        verifierClientExiste(clientId);
        return contactRepo.findById(contactId)
                .filter(c -> c.getClientId() != null && c.getClientId().equals(clientId))
                .orElseThrow(() -> new AppException(404, "Contact introuvable : " + contactId));
    }

    // ---------- Création ----------

    public ContactClient create(int clientId, ContactClient data, Integer userId) {
        Client client = verifierClientExiste(clientId);
        verifierContact(data);

        data.setId(null);
        data.setClientId(clientId);
        data.setNom(data.getNom().trim());
        data.setPrenom(nettoyer(data.getPrenom()));
        data.setFonction(nettoyer(data.getFonction()));
        data.setEmail(nettoyer(data.getEmail()));
        data.setTelephone(nettoyer(data.getTelephone()));

        List<ContactClient> existants = contactRepo.findByClientId(clientId);
        if (existants.isEmpty()) {
            data.setPrincipal(true);
        } else if (data.getPrincipal() == null) {
            data.setPrincipal(false);
        }

        ContactClient saved = Transaction.run(ds, conn -> {
            if (Boolean.TRUE.equals(data.getPrincipal())) {
                for (ContactClient autre : existants) {
                    if (Boolean.TRUE.equals(autre.getPrincipal())) {
                        autre.setPrincipal(false);
                        contactRepo.save(conn, autre);
                    }
                }
            }
            return contactRepo.save(conn, data);
        });

        if (auditService != null) {
            auditService.log(userId, "CREATION", "CONTACT_CLIENT", saved.getId(),
                    "Contact " + saved.getNom() + " ajouté au client " + client.getCode());
        }

        return saved;
    }

    // ---------- Modification ----------

    public ContactClient update(int clientId, int contactId, ContactClient data, Integer userId) {
        Client client = verifierClientExiste(clientId);
        verifierContact(data);
        ContactClient existing = findById(clientId, contactId);

        existing.setNom(data.getNom().trim());
        existing.setPrenom(nettoyer(data.getPrenom()));
        existing.setFonction(nettoyer(data.getFonction()));
        existing.setEmail(nettoyer(data.getEmail()));
        existing.setTelephone(nettoyer(data.getTelephone()));

        boolean devientPrincipal = Boolean.TRUE.equals(data.getPrincipal());
        if (data.getPrincipal() != null) {
            existing.setPrincipal(data.getPrincipal());
        }

        ContactClient updated = Transaction.run(ds, conn -> {
            if (devientPrincipal) {
                for (ContactClient autre : contactRepo.findByClientId(clientId)) {
                    if (Boolean.TRUE.equals(autre.getPrincipal()) && !autre.getId().equals(contactId)) {
                        autre.setPrincipal(false);
                        contactRepo.save(conn, autre);
                    }
                }
            }
            return contactRepo.save(conn, existing);
        });

        if (auditService != null) {
            auditService.log(userId, "MODIFICATION", "CONTACT_CLIENT", updated.getId(),
                    "Contact " + updated.getNom() + " modifié pour le client " + client.getCode());
        }

        return updated;
    }

    // ---------- Suppression ----------

    public void delete(int clientId, int contactId, Integer userId) {
        Client client = verifierClientExiste(clientId);
        ContactClient existing = findById(clientId, contactId);

        contactRepo.deleteById(contactId);

        if (auditService != null) {
            auditService.log(userId, "SUPPRESSION", "CONTACT_CLIENT", contactId,
                    "Contact " + existing.getNom() + " supprimé du client " + client.getCode());
        }
    }

    // ---------- Méthodes privées ----------

    private Client verifierClientExiste(int clientId) {
        return clientRepo.findById(clientId)
                .orElseThrow(() -> new AppException(404, "Client introuvable : " + clientId));
    }

    private void verifierContact(ContactClient c) {
        if (c == null || c.getNom() == null || c.getNom().isBlank()) {
            throw new AppException(400, "Le nom du contact est obligatoire");
        }
        if ((c.getEmail() == null || c.getEmail().isBlank())
                && (c.getTelephone() == null || c.getTelephone().isBlank())) {
            throw new AppException(400, "Renseignez au moins un e-mail ou un téléphone pour le contact");
        }
    }

    private String nettoyer(String val) {
        return (val == null || val.isBlank()) ? null : val.trim();
    }
}