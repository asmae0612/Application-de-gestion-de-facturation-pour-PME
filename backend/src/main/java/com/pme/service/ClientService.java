package com.pme.service;

import com.pme.domain.Client;
import com.pme.exception.AppException;
import com.pme.repository.ClientRepository;

import java.util.List;

public class ClientService {

    private final ClientRepository repo;

    public ClientService(ClientRepository repo) {
        this.repo = repo;
    }

    public List<Client> findAll() {
        return repo.findAll();
    }

    public Client findById(int id) {
        return repo.findById(id).orElseThrow(() -> new AppException(404, "Client introuvable : " + id));
    }

    public Client create(Client c) {
        verifier(c);
        c.setId(null);
        c.setActif(true);
        c.setCode("T" + System.nanoTime());                // code provisoire
        repo.save(c);                                      // INSERT : on récupère l'id
        c.setCode(String.format("CLI-%03d", c.getId()));   // CLI-001, CLI-002...
        return repo.save(c);                               // UPDATE du code
    }

    public Client update(int id, Client data) {
        verifier(data);
        Client c = findById(id);
        c.setType(data.getType());
        c.setNom(data.getNom());
        c.setEmail(data.getEmail());
        c.setTelephone(data.getTelephone());
        c.setAdresse(data.getAdresse());
        c.setIce(data.getIce());
        c.setDelaiPaiement(data.getDelaiPaiement());
        c.setRemise(data.getRemise());
        c.setPlafondEncours(data.getPlafondEncours());
        return repo.save(c);
    }

    // On ne supprime jamais un client : il a un historique
    public void deactivate(int id) {
        Client c = findById(id);
        c.setActif(false);
        repo.save(c);
    }

    private void verifier(Client c) {
        if (c.getNom() == null || c.getNom().isBlank())
            throw new AppException(400, "Le nom est obligatoire");
        if (!"PARTICULIER".equals(c.getType()) && !"PROFESSIONNEL".equals(c.getType()))
            throw new AppException(400, "Type invalide : PARTICULIER ou PROFESSIONNEL");
    }
}