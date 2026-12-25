package com.pme.service;

import com.pme.domain.AdresseClient;
import com.pme.domain.Client;
import com.pme.domain.ContactClient;
import com.pme.exception.AppException;
import com.pme.repository.AdresseClientRepository;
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
    private final AdresseClientRepository adresseRepo;
    private final DataSource ds;

    public ClientService(ClientRepository repo, ContactClientRepository contactRepo, DataSource ds) {
        this(repo, contactRepo, null, ds);
    }

    public ClientService(ClientRepository repo,
                         ContactClientRepository contactRepo,
                         AdresseClientRepository adresseRepo,
                         DataSource ds) {
        this.repo = repo;
        this.contactRepo = contactRepo;
        this.adresseRepo = adresseRepo;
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
        LocalDateTime now = LocalDateTime.now();
        c.setActif(true);
        if (c.getDelaiPaiement() == null) c.setDelaiPaiement(30);
        if (c.getRemise() == null) c.setRemise(BigDecimal.ZERO);
        if (c.getPays() == null || c.getPays().isBlank()) c.setPays("Maroc");
        if (c.getCreatedAt() == null) c.setCreatedAt(now);
        c.setUpdatedAt(now);
        c.setCode("TEMP");

        try (Connection conn = ds.getConnection()) {
            conn.setAutoCommit(false);
            try {
                repo.insert(conn, c);
                String code = String.format("CLI-%03d", c.getId());
                repo.updateCode(conn, c.getId(), code);
                c.setCode(code);

                creerContactInitialSiRenseigne(conn, c);
                creerAdresseInitialeSiRenseignee(conn, c);

                conn.commit();
                return c;
            } catch (Exception e) {
                try {
                    conn.rollback();
                } catch (SQLException ignored) {
                }
                if (e instanceof AppException ae) throw ae;
                throw new AppException(500, "Erreur création client : " + e.getMessage());
            } finally {
                try {
                    conn.setAutoCommit(true);
                } catch (SQLException ignored) {
                }
            }
        } catch (SQLException e) {
            throw new AppException(500, "Erreur connexion SQL : " + e.getMessage());
        }
    }

    private void creerContactInitialSiRenseigne(Connection conn, Client c) throws SQLException {
        if (contactRepo == null) return;
        boolean aEmail = c.getEmail() != null && !c.getEmail().isBlank();
        boolean aTel = c.getTelephone() != null && !c.getTelephone().isBlank();
        if (!aEmail && !aTel) return;

        ContactClient contact = new ContactClient();
        contact.setClientId(c.getId());
        contact.setNom(c.getNom().trim());
        contact.setPrenom(c.getPrenom());
        contact.setFonction("Contact principal");
        contact.setEmail(c.getEmail());
        contact.setTelephone(c.getTelephone());
        contact.setPrincipal(true);
        contactRepo.insert(conn, contact);
    }

    private void creerAdresseInitialeSiRenseignee(Connection conn, Client c) throws SQLException {
        if (adresseRepo == null) return;
        boolean aAdresse = c.getAdresse() != null && !c.getAdresse().isBlank();
        boolean aVille = c.getVille() != null && !c.getVille().isBlank();
        if (!aAdresse && !aVille) return;

        AdresseClient adresse = new AdresseClient();
        adresse.setClientId(c.getId());
        adresse.setType("FACTURATION");
        adresse.setLibelle("Adresse principale");
        adresse.setRue(aAdresse ? c.getAdresse().trim() : c.getVille().trim());
        adresse.setVille(c.getVille());
        adresse.setPays((c.getPays() != null && !c.getPays().isBlank()) ? c.getPays().trim() : "Maroc");
        adresse.setParDefaut(true);
        adresseRepo.insert(conn, adresse);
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
        c.setGrilleTarifaireId(data.getGrilleTarifaireId());
        if (data.getActif() != null) c.setActif(data.getActif());
        c.setUpdatedAt(LocalDateTime.now());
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