package com.pme.service;

import com.pme.domain.Service;
import com.pme.exception.AppException;
import com.pme.repository.ServiceRepository;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;

public class ServiceService {

    private static final String MODALITE_PAR_DEFAUT = "FORFAIT";

    private final ServiceRepository repo;
    private final DataSource ds;
    private final AuditService auditService;

    public ServiceService(ServiceRepository repo, DataSource ds, AuditService auditService) {
        this.repo = repo;
        this.ds = ds;
        this.auditService = auditService;
    }

    public List<Service> findAll() {
        return repo.findAll();
    }

    public Service findById(int id) {
        return repo.findById(id)
                .orElseThrow(() -> new AppException(404, "Service introuvable : " + id));
    }

    public Service create(Service s, Integer userId) {
        if (s == null || s.getDesignation() == null || s.getDesignation().isBlank()) {
            throw new AppException(400, "La désignation du service est obligatoire");
        }
        if (s.getTarif() != null && s.getTarif().compareTo(BigDecimal.ZERO) < 0) {
            throw new AppException(400, "Le tarif ne peut pas être négatif");
        }

        LocalDateTime now = LocalDateTime.now();
        s.setId(null);
        s.setActif(true);
        if (s.getTarif() == null) s.setTarif(BigDecimal.ZERO);
        if (s.getTauxTva() == null) s.setTauxTva(new BigDecimal("20"));
        if (s.getModaliteFacturation() == null || s.getModaliteFacturation().isBlank()) {
            s.setModaliteFacturation(MODALITE_PAR_DEFAUT);
        }
        s.setCreatedAt(now);
        s.setUpdatedAt(now);
        s.setCode("T" + (System.currentTimeMillis() % 1_000_000_000L));

        Service saved;
        try (Connection conn = ds.getConnection()) {
            conn.setAutoCommit(false);
            try {
                repo.save(conn, s);
                s.setCode(String.format("SRV-%03d", s.getId()));
                s.setUpdatedAt(LocalDateTime.now());
                saved = repo.save(conn, s);
                conn.commit();
            } catch (RuntimeException | SQLException e) {
                rollbackQuietly(conn);
                e.printStackTrace();
                if (e instanceof AppException ae) throw ae;
                String msg = e.getMessage() != null ? e.getMessage() : "Erreur SQL création service";
                throw new AppException(500, "Erreur SQL création service : " + msg);
            } finally {
                resetAutoCommitQuietly(conn);
            }
        } catch (SQLException e) {
            e.printStackTrace();
            throw new AppException(500, "Erreur connexion SQL");
        }

        auditService.log(userId, "CREATE", "SERVICE", saved.getId(), "Création service " + saved.getCode());
        return saved;
    }

    public Service update(int id, Service data, Integer userId) {
        if (data == null) {
            throw new AppException(400, "Données de mise à jour obligatoires");
        }
        if (data.getTarif() != null && data.getTarif().compareTo(BigDecimal.ZERO) < 0) {
            throw new AppException(400, "Le tarif ne peut pas être négatif");
        }

        Service saved;
        try (Connection conn = ds.getConnection()) {
            conn.setAutoCommit(false);
            try {
                Service s = repo.findById(conn, id)
                        .orElseThrow(() -> new AppException(404, "Service introuvable : " + id));

                if (data.getDesignation() != null && !data.getDesignation().isBlank()) {
                    s.setDesignation(data.getDesignation());
                }
                if (data.getDescription() != null) s.setDescription(data.getDescription());
                s.setCategorieId(data.getCategorieId());
                if (data.getTarif() != null) s.setTarif(data.getTarif());
                if (data.getModaliteFacturation() != null && !data.getModaliteFacturation().isBlank()) {
                    s.setModaliteFacturation(data.getModaliteFacturation());
                } else if (s.getModaliteFacturation() == null || s.getModaliteFacturation().isBlank()) {
                    s.setModaliteFacturation(MODALITE_PAR_DEFAUT);
                }
                if (data.getTauxTva() != null) s.setTauxTva(data.getTauxTva());
                if (data.getActif() != null) s.setActif(data.getActif());
                s.setUpdatedAt(LocalDateTime.now());

                saved = repo.save(conn, s);
                conn.commit();
            } catch (RuntimeException | SQLException e) {
                rollbackQuietly(conn);
                e.printStackTrace();
                if (e instanceof AppException ae) throw ae;
                String msg = e.getMessage() != null ? e.getMessage() : "Erreur SQL mise à jour service";
                throw new AppException(500, "Erreur SQL mise à jour service : " + msg);
            } finally {
                resetAutoCommitQuietly(conn);
            }
        } catch (SQLException e) {
            e.printStackTrace();
            throw new AppException(500, "Erreur connexion SQL");
        }

        auditService.log(userId, "UPDATE", "SERVICE", saved.getId(), "Mise à jour service " + saved.getCode());
        return saved;
    }

    public void deactivate(int id, Integer userId) {
        String code;
        try (Connection conn = ds.getConnection()) {
            conn.setAutoCommit(false);
            try {
                Service s = repo.findById(conn, id)
                        .orElseThrow(() -> new AppException(404, "Service introuvable : " + id));
                code = s.getCode();
                s.setActif(false);
                s.setUpdatedAt(LocalDateTime.now());
                repo.save(conn, s);
                conn.commit();
            } catch (RuntimeException | SQLException e) {
                rollbackQuietly(conn);
                e.printStackTrace();
                if (e instanceof AppException ae) throw ae;
                throw new AppException(500, "Erreur SQL désactivation service");
            } finally {
                resetAutoCommitQuietly(conn);
            }
        } catch (SQLException e) {
            e.printStackTrace();
            throw new AppException(500, "Erreur connexion SQL");
        }

        auditService.log(userId, "DEACTIVATE", "SERVICE", id, "Désactivation service " + code);
    }

    public void delete(int id, Integer userId) {
        Service s = findById(id);

        if (repo.estCommande(id)) {
            auditService.log(
                    userId,
                    "DELETE_BLOCKED",
                    "SERVICE",
                    id,
                    "Suppression refusée : service " + s.getCode() + " (" + s.getDesignation() + ") déjà présent dans une commande"
            );
            throw new AppException(
                    409,
                    "Impossible de supprimer le service " + s.getCode() + " : il est déjà lié à une commande"
            );
        }

        String categorie = s.getCategorieNom() != null
                ? s.getCategorieNom()
                : (s.getCategorieId() == null ? "aucune" : "#" + s.getCategorieId());
        String description = (s.getDescription() == null || s.getDescription().isBlank())
                ? "-" : s.getDescription();

        boolean supprime;
        try {
            supprime = repo.deleteById(id);
        } catch (AppException e) {
            auditService.log(userId, "DELETE_BLOCKED", "SERVICE", id,
                    "Suppression refusée : service " + s.getCode() + " (" + s.getDesignation() + ") : " + e.getMessage());
            throw e;
        }
        if (!supprime) {
            throw new AppException(404, "Service introuvable : " + id);
        }

        auditService.log(
                userId,
                "DELETE",
                "SERVICE",
                id,
                String.format(
                        "Suppression service %s (%s) | tarif=%s tva=%s modalite=%s catId=%s | categorie=%s | description=%s",
                        s.getCode(),
                        s.getDesignation(),
                        s.getTarif(),
                        s.getTauxTva(),
                        s.getModaliteFacturation(),
                        s.getCategorieId() == null ? "null" : s.getCategorieId(),
                        categorie,
                        description
                )
        );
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