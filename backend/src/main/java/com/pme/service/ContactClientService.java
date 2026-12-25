package com.pme.service;

import com.pme.domain.Client;
import com.pme.domain.ContactClient;
import com.pme.exception.AppException;
import com.pme.exception.RepositoryException;
import com.pme.repository.ClientRepository;
import com.pme.repository.ContactClientRepository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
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

    public ContactClient create(int clientId, ContactClient data, Integer userId) {
        Client client = verifierClientExiste(clientId);
        verifierContact(data);

        data.setClientId(clientId);
        data.setNom(data.getNom().trim());
        data.setPrenom(nettoyer(data.getPrenom()));
        data.setFonction(nettoyer(data.getFonction()));
        data.setEmail(nettoyer(data.getEmail()));
        data.setTelephone(nettoyer(data.getTelephone()));

        List<ContactClient> existants = contactRepo.findByClientId(clientId);
        boolean principal = existants.isEmpty() || Boolean.TRUE.equals(data.getPrincipal());
        data.setPrincipal(principal);

        ContactClient saved;
        try (Connection conn = ds.getConnection()) {
            conn.setAutoCommit(false);
            try {
                if (principal) {
                    contactRepo.clearPrincipal(conn, clientId, null);
                }
                saved = contactRepo.insert(conn, data);
                conn.commit();
            } catch (RuntimeException | SQLException e) {
                rollbackQuietly(conn);
                if (e instanceof AppException ae) throw ae;
                if (e instanceof RepositoryException re) throw re;
                throw new AppException(500, "Erreur création contact");
            } finally {
                resetAutoCommitQuietly(conn);
            }
        } catch (SQLException e) {
            throw new AppException(500, "Erreur connexion SQL");
        }

        if (auditService != null) {
            auditService.log(userId, "CREATION", "CONTACT_CLIENT", saved.getId(),
                    "Contact " + saved.getNom() + " ajouté au client " + client.getCode());
        }
        return saved;
    }

    public ContactClient update(int clientId, int contactId, ContactClient data, Integer userId) {
        Client client = verifierClientExiste(clientId);
        verifierContact(data);
        ContactClient existing = findById(clientId, contactId);

        existing.setNom(data.getNom().trim());
        existing.setPrenom(nettoyer(data.getPrenom()));
        existing.setFonction(nettoyer(data.getFonction()));
        existing.setEmail(nettoyer(data.getEmail()));
        existing.setTelephone(nettoyer(data.getTelephone()));
        if (data.getPrincipal() != null) {
            existing.setPrincipal(data.getPrincipal());
        }
        boolean principal = Boolean.TRUE.equals(existing.getPrincipal());

        ContactClient updated;
        try (Connection conn = ds.getConnection()) {
            conn.setAutoCommit(false);
            try {
                if (principal) {
                    contactRepo.clearPrincipal(conn, clientId, contactId);
                }
                updated = contactRepo.update(conn, existing);
                conn.commit();
            } catch (RuntimeException | SQLException e) {
                rollbackQuietly(conn);
                if (e instanceof AppException ae) throw ae;
                if (e instanceof RepositoryException re) throw re;
                throw new AppException(500, "Erreur modification contact");
            } finally {
                resetAutoCommitQuietly(conn);
            }
        } catch (SQLException e) {
            throw new AppException(500, "Erreur connexion SQL");
        }

        if (auditService != null) {
            auditService.log(userId, "MODIFICATION", "CONTACT_CLIENT", updated.getId(),
                    "Contact " + updated.getNom() + " modifié pour le client " + client.getCode());
        }
        return updated;
    }

    public void delete(int clientId, int contactId, Integer userId) {
        Client client = verifierClientExiste(clientId);
        ContactClient existing = findById(clientId, contactId);

        contactRepo.deleteById(contactId);

        if (auditService != null) {
            auditService.log(userId, "SUPPRESSION", "CONTACT_CLIENT", contactId,
                    "Contact " + existing.getNom() + " supprimé du client " + client.getCode());
        }
    }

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