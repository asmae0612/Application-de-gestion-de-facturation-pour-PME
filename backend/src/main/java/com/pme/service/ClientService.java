package com.pme.service;

import com.pme.domain.Client;
import com.pme.domain.Commande;
import com.pme.domain.Facture;
import com.pme.domain.Litige;
import com.pme.domain.Paiement;
import com.pme.domain.PaiementFacture;
import com.pme.exception.AppException;
import com.pme.orm.Transaction;
import com.pme.repository.ClientRepository;
import com.pme.repository.CommandeRepository;
import com.pme.repository.ContactClientRepository;
import com.pme.repository.FactureRepository;
import com.pme.repository.LitigeRepository;
import com.pme.repository.PaiementFactureRepository;
import com.pme.repository.PaiementRepository;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public class ClientService {

    private final ClientRepository repo;
    private final ContactClientRepository contactRepo;
    private final CommandeRepository commandeRepo;
    private final FactureRepository factureRepo;
    private final PaiementRepository paiementRepo;
    private final PaiementFactureRepository paiementFactureRepo;
    private final LitigeRepository litigeRepo;
    private final DataSource ds;

    public ClientService(ClientRepository repo,
                         ContactClientRepository contactRepo,
                         CommandeRepository commandeRepo,
                         FactureRepository factureRepo,
                         PaiementRepository paiementRepo,
                         PaiementFactureRepository paiementFactureRepo,
                         LitigeRepository litigeRepo,
                         DataSource ds) {
        this.repo = repo;
        this.contactRepo = contactRepo;
        this.commandeRepo = commandeRepo;
        this.factureRepo = factureRepo;
        this.paiementRepo = paiementRepo;
        this.paiementFactureRepo = paiementFactureRepo;
        this.litigeRepo = litigeRepo;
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

        List<Commande> commandes = commandeRepo.findAll().stream()
                .filter(c -> c.getClientId() != null && c.getClientId().equals(id))
                .toList();

        List<Facture> factures = factureRepo.findAll().stream()
                .filter(f -> f.getClientId() != null && f.getClientId().equals(id))
                .toList();

        Set<Integer> factureIds = factures.stream()
                .map(Facture::getId)
                .filter(fid -> fid != null)
                .collect(Collectors.toSet());

        Set<Integer> paiementIds = paiementFactureRepo.findAll().stream()
                .filter(pf -> pf.getFactureId() != null && factureIds.contains(pf.getFactureId()))
                .map(PaiementFacture::getPaiementId)
                .filter(pid -> pid != null)
                .collect(Collectors.toSet());

        List<Paiement> paiements = paiementRepo.findAll().stream()
                .filter(p -> p.getId() != null && paiementIds.contains(p.getId()))
                .toList();

        List<Litige> litiges = litigeRepo.findAll().stream()
                .filter(l -> l.getFactureId() != null && factureIds.contains(l.getFactureId()))
                .toList();

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("client", client);
        res.put("contacts", contactRepo.findByClientId(id));
        res.put("commandes", commandes);
        res.put("factures", factures);
        res.put("paiements", paiements);
        res.put("litiges", litiges);
        return res;
    }

    public Client create(Client c) {
        verifier(c);
        c.setId(null);
        c.setActif(true);
        if (c.getDelaiPaiement() == null) c.setDelaiPaiement(30);
        if (c.getRemise() == null) c.setRemise(BigDecimal.ZERO);
        if (c.getPays() == null || c.getPays().isBlank()) c.setPays("Maroc");
        if (c.getCreatedAt() == null) c.setCreatedAt(LocalDateTime.now());
        c.setCode("T" + System.nanoTime());

        return Transaction.run(ds, conn -> {
            repo.save(conn, c);
            c.setCode(String.format("CLI-%03d", c.getId()));
            return repo.save(conn, c);
        });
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
        c.setPays(data.getPays() != null && !data.getPays().isBlank() ? data.getPays() : c.getPays());
        c.setIce(data.getIce());
        c.setDelaiPaiement(data.getDelaiPaiement() != null ? data.getDelaiPaiement() : c.getDelaiPaiement());
        c.setRemise(data.getRemise() != null ? data.getRemise() : c.getRemise());
        c.setPlafondEncours(data.getPlafondEncours());
        if (data.getActif() != null) c.setActif(data.getActif());
        return repo.save(c);
    }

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