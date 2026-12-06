package com.pme.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.pme.domain.Devis;
import com.pme.domain.DevisLigne;
import com.pme.domain.Produit;
import com.pme.exception.AppException;
import com.pme.orm.Transaction;
import com.pme.repository.ClientRepository;
import com.pme.repository.DevisLigneRepository;
import com.pme.repository.DevisRepository;
import com.pme.repository.DevisVersionRepository;
import com.pme.repository.ProduitRepository;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class DevisService {

    private static final Set<String> ETATS =
            Set.of("EN_PREPARATION", "ENVOYE", "ACCEPTE", "REFUSE", "EXPIRE");

    private static final ObjectMapper JSON = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

    private final DevisRepository devisRepo;
    private final ClientRepository clientRepo;
    private final DataSource ds;
    private final AuditService auditService;
    private final DevisLigneRepository ligneRepo;
    private final DevisVersionRepository versionRepo;
    private final ProduitRepository produitRepo;

    public DevisService(DevisRepository devisRepo, ClientRepository clientRepo,
                        DataSource ds, AuditService auditService) {
        this.devisRepo = devisRepo;
        this.clientRepo = clientRepo;
        this.ds = ds;
        this.auditService = auditService;
        this.ligneRepo = new DevisLigneRepository(ds);
        this.versionRepo = new DevisVersionRepository(ds);
        this.produitRepo = new ProduitRepository(ds);
    }

    // ---------- Lecture ----------

    public List<Devis> findAll() {
        return devisRepo.findAll();
    }

    public Devis findById(int id) {
        Devis d = devisRepo.findById(id)
                .orElseThrow(() -> new AppException(404, "Devis introuvable : " + id));
        d.setLignes(ligneRepo.findByDevis(id));
        return d;
    }

    public List<Devis> findByClient(int clientId) {
        return devisRepo.findByClient(clientId);
    }

    public List<Map<String, Object>> versions(int id) {
        findById(id);
        return versionRepo.findByDevis(id);
    }

    // ---------- Création ----------

    public Devis create(Devis d, Integer userId) {
        if (d.getClientId() == null) throw new AppException(400, "clientId obligatoire");
        clientRepo.findById(d.getClientId())
                .orElseThrow(() -> new AppException(404, "Client introuvable : " + d.getClientId()));

        List<DevisLigne> lignes = d.getLignes();
        LocalDateTime now = LocalDateTime.now();

        d.setId(null);
        d.setNumero("T" + System.nanoTime());
        if (d.getDateEtablissement() == null) d.setDateEtablissement(LocalDate.now());
        if (d.getDateValidite() == null) d.setDateValidite(d.getDateEtablissement().plusDays(30));
        verifierDates(d);
        d.setEtat("EN_PREPARATION");
        d.setVersionCourante(1);
        d.setTotalHt(BigDecimal.ZERO);
        d.setTotalTva(BigDecimal.ZERO);
        d.setTotalTtc(BigDecimal.ZERO);
        d.setCreatedAt(now);
        d.setUpdatedAt(now);

        // devis + lignes + totaux + version 1 : tout réussit ou tout est annulé
        Devis created = Transaction.run(ds, conn -> {
            devisRepo.save(conn, d);
            d.setNumero(String.format("DEV-%03d", d.getId()));
            if (lignes != null && !lignes.isEmpty()) {
                appliquerLignes(conn, d, lignes);
            }
            devisRepo.save(conn, d);
            enregistrerVersion(conn, d, "Creation");
            return d;
        });

        if (auditService != null) {
            auditService.log(userId, "CREATE", "DEVIS", created.getId(),
                    "Creation devis " + created.getNumero() + " pour client " + created.getClientId());
        }
        return created;
    }

    // ---------- Modification ----------

    public Devis update(int id, Devis data, Integer userId) {
        Devis d = devisRepo.findById(id)
                .orElseThrow(() -> new AppException(404, "Devis introuvable : " + id));

        if ("ACCEPTE".equals(d.getEtat())) {
            throw new AppException(400, "Un devis accepté ne peut plus être modifié");
        }
        if (data.getClientId() != null) {
            clientRepo.findById(data.getClientId())
                    .orElseThrow(() -> new AppException(404, "Client introuvable : " + data.getClientId()));
            d.setClientId(data.getClientId());
        }
        if (data.getDateValidite() != null) d.setDateValidite(data.getDateValidite());
        if (data.getNotes() != null) d.setNotes(data.getNotes());
        verifierDates(d);

        d.setVersionCourante(d.getVersionCourante() + 1);
        d.setUpdatedAt(LocalDateTime.now());

        List<DevisLigne> lignes = data.getLignes();
        Devis updated = Transaction.run(ds, conn -> {
            if (lignes != null && !lignes.isEmpty()) {
                appliquerLignes(conn, d, lignes);        // remplace les lignes et recalcule
            } else {
                d.setLignes(ligneRepo.findByDevis(d.getId()));
            }
            devisRepo.save(conn, d);
            enregistrerVersion(conn, d, "Modification");
            return d;
        });

        if (auditService != null) {
            auditService.log(userId, "UPDATE", "DEVIS", updated.getId(),
                    "Mise a jour devis " + updated.getNumero() + " (v" + updated.getVersionCourante() + ")");
        }
        return updated;
    }

    // ---------- Changement d'état ----------

    public Devis changeEtat(int id, String nouvelEtat, Integer userId) {
        if (nouvelEtat == null || !ETATS.contains(nouvelEtat)) {
            throw new AppException(400, "Etat invalide : EN_PREPARATION, ENVOYE, ACCEPTE, REFUSE ou EXPIRE");
        }
        Devis d = findById(id);
        if ("ACCEPTE".equals(d.getEtat())) {
            throw new AppException(400, "Un devis accepté ne peut plus changer d'état");
        }
        d.setEtat(nouvelEtat);
        d.setUpdatedAt(LocalDateTime.now());
        Devis saved = devisRepo.save(d);
        saved.setLignes(d.getLignes());

        if (auditService != null) {
            auditService.log(userId, "CHANGE_ETAT", "DEVIS", saved.getId(),
                    "Nouvel etat " + saved.getEtat() + " pour devis " + saved.getNumero());
        }
        return saved;
    }

    // ---------- Méthodes privées ----------

    private void verifierDates(Devis d) {
        if (d.getDateValidite().isBefore(d.getDateEtablissement())) {
            throw new AppException(400, "La date de validite ne peut pas etre avant la date d'etablissement");
        }
    }

    // Remplace les lignes, calcule chaque total et les totaux du devis
    private void appliquerLignes(Connection conn, Devis d, List<DevisLigne> lignes) {
        ligneRepo.deleteByDevis(conn, d.getId());

        BigDecimal cent = new BigDecimal("100");
        BigDecimal ht = BigDecimal.ZERO;
        BigDecimal tva = BigDecimal.ZERO;
        List<DevisLigne> enregistrees = new ArrayList<>();

        for (DevisLigne l : lignes) {
            completer(conn, l);

            // total HT de la ligne = prix x quantité x (1 - remise %)
            BigDecimal brut = l.getPrixUnitaire().multiply(BigDecimal.valueOf(l.getQuantite()));
            BigDecimal ligneHt = brut.multiply(cent.subtract(l.getRemise()))
                    .divide(cent, 2, RoundingMode.HALF_UP);

            l.setId(null);
            l.setDevisId(d.getId());
            l.setTotalHt(ligneHt);
            ligneRepo.save(conn, l);

            ht = ht.add(ligneHt);
            tva = tva.add(ligneHt.multiply(l.getTauxTva()).divide(cent, 2, RoundingMode.HALF_UP));
            enregistrees.add(l);
        }
        d.setTotalHt(ht);
        d.setTotalTva(tva);
        d.setTotalTtc(ht.add(tva));
        d.setLignes(enregistrees);
    }

    // Vérifie une ligne et complète ce qui manque (depuis le produit)
    private void completer(Connection conn, DevisLigne l) {
        if ((l.getProduitId() == null) == (l.getServiceId() == null))
            throw new AppException(400, "Une ligne doit avoir un produitId OU un serviceId");
        if (l.getQuantite() == null || l.getQuantite() <= 0)
            throw new AppException(400, "La quantité doit être positive");

        if (l.getProduitId() != null) {
            Produit p = produitRepo.findById(conn, l.getProduitId())
                    .orElseThrow(() -> new AppException(404, "Produit introuvable : " + l.getProduitId()));
            if (l.getDesignation() == null || l.getDesignation().isBlank()) l.setDesignation(p.getNom());
            if (l.getPrixUnitaire() == null) l.setPrixUnitaire(p.getPrixVente());
            if (l.getTauxTva() == null) l.setTauxTva(p.getTauxTva());
        }
        if (l.getDesignation() == null || l.getDesignation().isBlank())
            throw new AppException(400, "designation obligatoire");
        if (l.getPrixUnitaire() == null) throw new AppException(400, "prixUnitaire obligatoire");
        if (l.getTauxTva() == null) throw new AppException(400, "tauxTva obligatoire");

        // Grille tarifaire : plus de 20 pièces => 10 % de remise minimum
        if (l.getRemise() == null) l.setRemise(BigDecimal.ZERO);
        BigDecimal remiseGros = new BigDecimal("10");
        if (l.getQuantite() > 20 && l.getRemise().compareTo(remiseGros) < 0) {
            l.setRemise(remiseGros);
        }
    }

    // Photographie du devis (avec ses lignes) dans devis_version
    private void enregistrerVersion(Connection conn, Devis d, String motif) {
        try {
            versionRepo.insert(conn, d.getId(), d.getVersionCourante(),
                    JSON.writeValueAsString(d), d.getTotalTtc(), motif);
        } catch (JsonProcessingException e) {
            throw new AppException(500, "Impossible d'enregistrer la version");
        }
    }
}