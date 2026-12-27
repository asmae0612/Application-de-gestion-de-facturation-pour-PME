package com.pme.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.pme.domain.Devis;
import com.pme.domain.DevisVersion;
import com.pme.exception.AppException;
import com.pme.repository.DevisLigneRepository;
import com.pme.repository.DevisRepository;
import com.pme.repository.DevisVersionRepository;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;

public class DevisVersionService {

    private final DevisVersionRepository versionRepo;
    private final DevisRepository devisRepo;
    private final DevisLigneRepository ligneRepo;
    private final DataSource ds;
    private final AuditService auditService;
    private final ObjectMapper mapper;

    public DevisVersionService(DevisVersionRepository versionRepo,
                               DevisRepository devisRepo,
                               DataSource ds,
                               AuditService auditService) {
        this.versionRepo = versionRepo;
        this.devisRepo = devisRepo;
        this.ligneRepo = new DevisLigneRepository(ds);
        this.ds = ds;
        this.auditService = auditService;
        this.mapper = new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    }

    public List<DevisVersion> findByDevis(int devisId) {
        devisRepo.findById(devisId)
                .orElseThrow(() -> new AppException(404, "Devis introuvable : " + devisId));
        return versionRepo.findByDevis(devisId);
    }

    public DevisVersion enregistrerSnapshot(Connection conn, Devis devis, String motif, Integer userId)
            throws SQLException {
        if (devis == null || devis.getId() == null) {
            throw new SQLException("Devis invalide pour l'enregistrement du snapshot");
        }

        if (devis.getLignes() == null || devis.getLignes().isEmpty()) {
            devis.setLignes(ligneRepo.findByDevis(devis.getId()));
        }

        int nextNum = versionRepo.nextNumeroVersion(conn, devis.getId());

        DevisVersion v = new DevisVersion();
        v.setDevisId(devis.getId());
        v.setNumeroVersion(nextNum);
        v.setTotalTtc(devis.getTotalTtc() == null ? BigDecimal.ZERO : devis.getTotalTtc());
        v.setMotif((motif == null || motif.isBlank()) ? "Snapshot automatique" : motif);
        v.setCreatedAt(LocalDateTime.now());

        try {
            v.setContenu(mapper.writeValueAsString(devis));
        } catch (JsonProcessingException e) {
            v.setContenu("{}");
        }

        return versionRepo.save(conn, v);
    }

    public DevisVersion creerSnapshotManuel(int devisId, String commentaire, Integer userId) {
        DevisVersion saved;
        try (Connection conn = ds.getConnection()) {
            conn.setAutoCommit(false);
            try {
                Devis d = devisRepo.findById(conn, devisId)
                        .orElseThrow(() -> new AppException(404, "Devis introuvable : " + devisId));

                if ("ACCEPTE".equals(d.getEtat())) {
                    throw new AppException(400,
                            "Un devis accepté ne peut plus recevoir de nouvelle version");
                }

                d.setLignes(ligneRepo.findByDevis(devisId));
                saved = enregistrerSnapshot(conn, d,
                        commentaire == null || commentaire.isBlank() ? "Snapshot manuel" : commentaire,
                        userId);
                conn.commit();
            } catch (RuntimeException | SQLException e) {
                conn.rollback();
                if (e instanceof AppException ae) throw ae;
                throw new AppException(500, "Erreur SQL creation version devis");
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new AppException(500, "Erreur connexion SQL");
        }

        if (auditService != null) {
            auditService.log(userId, "VERSION", "DEVIS", devisId,
                    "Version v" + saved.getNumeroVersion() + " enregistrée");
        }
        return saved;
    }
}