package com.pme.service;

import com.pme.domain.Devis;
import com.pme.exception.AppException;
import com.pme.orm.Transaction;
import com.pme.repository.ClientRepository;
import com.pme.repository.DevisRepository;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public class DevisService {

    private final DevisRepository devisRepo;
    private final ClientRepository clientRepo;
    private final DataSource ds;
    private final AuditService auditService;

    public DevisService(DevisRepository devisRepo, ClientRepository clientRepo, DataSource ds, AuditService auditService) {
        this.devisRepo = devisRepo;
        this.clientRepo = clientRepo;
        this.ds = ds;
        this.auditService = auditService;
    }

    public List<Devis> findAll() {
        return devisRepo.findAll();
    }

    public Devis findById(int id) {
        return devisRepo.findById(id)
                .orElseThrow(() -> new AppException(404, "Devis introuvable : " + id));
    }

    public List<Devis> findByClient(int clientId) {
        return devisRepo.findByClient(clientId);
    }

    public Devis create(Devis d, Integer userId) {
        verifier(d);

        clientRepo.findById(d.getClientId())
                .orElseThrow(() -> new AppException(404, "Client introuvable : " + d.getClientId()));

        LocalDateTime now = LocalDateTime.now();
        d.setId(null);
        d.setNumero("T" + System.nanoTime());

        if (d.getDateEtablissement() == null) {
            d.setDateEtablissement(LocalDate.now());
        }
        if (d.getEtat() == null || d.getEtat().isBlank()) {
            d.setEtat("EN_PREPARATION");
        }
        if (d.getVersionCourante() == null) {
            d.setVersionCourante(1);
        }

        BigDecimal ht = d.getTotalHt() != null ? d.getTotalHt() : BigDecimal.ZERO;
        BigDecimal tva = d.getTotalTva() != null ? d.getTotalTva() : BigDecimal.ZERO;
        BigDecimal ttc = d.getTotalTtc() != null ? d.getTotalTtc() : ht.add(tva);

        d.setTotalHt(ht);
        d.setTotalTva(tva);
        d.setTotalTtc(ttc);
        d.setCreatedAt(now);
        d.setUpdatedAt(now);

        Devis created = Transaction.run(ds, conn -> {
            devisRepo.save(conn, d);
            d.setNumero(String.format("DEV-%03d", d.getId()));
            d.setUpdatedAt(LocalDateTime.now());
            return devisRepo.save(conn, d);
        });

        if (auditService != null) {
            auditService.log(userId, "CREATE", "DEVIS", created.getId(),
                    "Creation devis " + created.getNumero() + " pour client " + created.getClientId());
        }

        return created;
    }

    public Devis update(int id, Devis data, Integer userId) {
        verifier(data);
        Devis d = findById(id);

        clientRepo.findById(data.getClientId())
                .orElseThrow(() -> new AppException(404, "Client introuvable : " + data.getClientId()));

        d.setClientId(data.getClientId());
        if (data.getDateEtablissement() != null) {
            d.setDateEtablissement(data.getDateEtablissement());
        }
        d.setDateValidite(data.getDateValidite());
        if (data.getEtat() != null && !data.getEtat().isBlank()) {
            d.setEtat(data.getEtat());
        }
        if (data.getVersionCourante() != null) {
            d.setVersionCourante(data.getVersionCourante());
        }

        BigDecimal ht = data.getTotalHt() != null
                ? data.getTotalHt()
                : (d.getTotalHt() != null ? d.getTotalHt() : BigDecimal.ZERO);
        BigDecimal tva = data.getTotalTva() != null
                ? data.getTotalTva()
                : (d.getTotalTva() != null ? d.getTotalTva() : BigDecimal.ZERO);
        BigDecimal ttc = data.getTotalTtc() != null ? data.getTotalTtc() : ht.add(tva);

        d.setTotalHt(ht);
        d.setTotalTva(tva);
        d.setTotalTtc(ttc);
        d.setNotes(data.getNotes());
        d.setUpdatedAt(LocalDateTime.now());

        Devis updated = devisRepo.save(d);

        if (auditService != null) {
            auditService.log(userId, "UPDATE", "DEVIS", updated.getId(),
                    "Mise a jour devis " + updated.getNumero());
        }

        return updated;
    }

    public Devis changeEtat(int id, String nouvelEtat, Integer userId) {
        if (nouvelEtat == null || nouvelEtat.isBlank()) {
            throw new AppException(400, "L'etat est obligatoire");
        }
        Devis d = findById(id);
        d.setEtat(nouvelEtat);
        d.setUpdatedAt(LocalDateTime.now());
        Devis saved = devisRepo.save(d);

        if (auditService != null) {
            auditService.log(userId, "CHANGE_ETAT", "DEVIS", saved.getId(),
                    "Nouvel etat " + saved.getEtat() + " pour devis " + saved.getNumero());
        }

        return saved;
    }

    private void verifier(Devis d) {
        if (d == null) {
            throw new AppException(400, "Le devis est obligatoire");
        }
        if (d.getClientId() == null) {
            throw new AppException(400, "Le clientId est obligatoire");
        }
        if (d.getDateEtablissement() != null && d.getDateValidite() != null
                && d.getDateValidite().isBefore(d.getDateEtablissement())) {
            throw new AppException(400, "La date de validite ne peut pas etre avant la date d'etablissement");
        }
        if (d.getTotalHt() != null && d.getTotalHt().compareTo(BigDecimal.ZERO) < 0) {
            throw new AppException(400, "Le total HT ne peut pas etre negatif");
        }
        if (d.getTotalTva() != null && d.getTotalTva().compareTo(BigDecimal.ZERO) < 0) {
            throw new AppException(400, "Le total TVA ne peut pas etre negatif");
        }
    }
}