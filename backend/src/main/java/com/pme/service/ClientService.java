package com.pme.service;

import com.pme.domain.Client;
import com.pme.exception.AppException;
import com.pme.repository.ClientRepository;
import com.pme.repository.ContactClientRepository;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ClientService {

    private final ClientRepository repo;
    private final ContactClientRepository contactRepo;
    private final DataSource ds;

    public ClientService(ClientRepository repo, ContactClientRepository contactRepo, DataSource ds) {
        this.repo = repo;
        this.contactRepo = contactRepo;
        this.ds = ds;
    }

    public List<Client> findAll() {
        return repo.findAll();
    }

    public Client findById(int id) {
        return repo.findById(id).orElseThrow(() -> new AppException(404, "Client introuvable : " + id));
    }

    public Map<String, Object> getHistorique(int id) {
        Client client = findById(id);
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("client", client);
        res.put("contacts", contactRepo.findByClientId(id));
        res.put("commandes", repo.findCommandesByClientId(id));
        res.put("factures", repo.findFacturesByClientId(id));
        res.put("paiements", repo.findPaiementsByClientId(id));
        res.put("litiges", repo.findLitigesByClientId(id));
        return res;
    }

    public Client create(Client c) {
        verifier(c);
        c.setActif(true);
        if (c.getDelaiPaiement() == null) c.setDelaiPaiement(30);
        if (c.getRemise() == null) c.setRemise(BigDecimal.ZERO);
        if (c.getPays() == null || c.getPays().isBlank()) c.setPays("Maroc");
        if (c.getCreatedAt() == null) c.setCreatedAt(LocalDateTime.now());
        c.setCode("TEMP");

        try (Connection conn = ds.getConnection()) {
            conn.setAutoCommit(false);
            try {
                repo.insert(conn, c);
                String code = String.format("CLI-%03d", c.getId());
                repo.updateCode(conn, c.getId(), code);
                c.setCode(code);
                conn.commit();
                return c;
            } catch (Exception e) {
                conn.rollback();
                throw new RuntimeException("Erreur création client", e);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Erreur connexion SQL", e);
        }
    }

    public Client update(int id, Client data) {
        verifier(data);
        Client c = findById(id);
        c.setType(data.getType());
        c.setNom(data.getNom());
        c.setPrenom(data.getPrenom());
        c.setEmail(data.getEmail());
        c.setTelephone(data.getTelephone());
        c.setAdresse(data.getAdresse());
        c.setVille(data.getVille());
        if (data.getPays() != null && !data.getPays().isBlank()) c.setPays(data.getPays());
        c.setIce(data.getIce());
        if (data.getDelaiPaiement() != null) c.setDelaiPaiement(data.getDelaiPaiement());
        if (data.getRemise() != null) c.setRemise(data.getRemise());
        c.setPlafondEncours(data.getPlafondEncours());
        if (data.getActif() != null) c.setActif(data.getActif());
        return repo.update(c);
    }

    public void deactivate(int id) {
        findById(id);
        repo.deactivate(id);
    }

    private void verifier(Client c) {
        if (c.getNom() == null || c.getNom().isBlank())
            throw new AppException(400, "Le nom est obligatoire");
        if (!"PARTICULIER".equals(c.getType()) && !"PROFESSIONNEL".equals(c.getType()))
            throw new AppException(400, "Type invalide : PARTICULIER ou PROFESSIONNEL");
    }
}