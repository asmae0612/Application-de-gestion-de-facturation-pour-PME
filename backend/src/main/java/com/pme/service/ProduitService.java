package com.pme.service;

import com.pme.domain.Produit;
import com.pme.exception.AppException;
import com.pme.repository.ProduitRepository;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Instant;
import java.util.List;

public class ProduitService {

    private static final int SEUIL_STOCK_BAS_DEFAUT = 5;
    private static final int SEUIL_REMISE_GROS = 20;
    private static final BigDecimal REMISE_GROS_POURCENT = new BigDecimal("10");

    private final ProduitRepository repo;
    private final DataSource ds;
    private final AuditService auditService;

    public ProduitService(ProduitRepository repo, DataSource ds, AuditService auditService) {
        this.repo = repo;
        this.ds = ds;
        this.auditService = auditService;
    }

    public List<Produit> findAll() {
        return repo.findAll();
    }

    public Produit findById(int id) {
        return repo.findById(id)
                .orElseThrow(() -> new AppException(404, "Produit introuvable : " + id));
    }

    public Produit create(Produit p, Integer userId) {
        if (p == null || p.getNom() == null || p.getNom().isBlank()) {
            throw new AppException(400, "Le nom du produit est obligatoire");
        }
        if (p.getQuantiteStock() != null && p.getQuantiteStock() < 0) {
            throw new AppException(400, "La quantité en stock ne peut pas être négative");
        }

        Instant now = Instant.now();
        p.setId(null);
        p.setActif(true);
        if (p.getGereEnStock() == null) p.setGereEnStock(true);
        if (p.getQuantiteStock() == null) p.setQuantiteStock(0);
        if (p.getSeuilAlerte() == null) p.setSeuilAlerte(SEUIL_STOCK_BAS_DEFAUT);
        if (p.getTauxTva() == null) p.setTauxTva(new BigDecimal("20"));
        p.setCreatedAt(now);
        p.setUpdatedAt(now);
        p.setCode("T" + System.nanoTime());

        Produit saved;
        try (Connection conn = ds.getConnection()) {
            conn.setAutoCommit(false);
            try {
                repo.save(conn, p);
                p.setCode(String.format("PRD-%03d", p.getId()));
                p.setUpdatedAt(Instant.now());
                saved = repo.save(conn, p);
                conn.commit();
            } catch (RuntimeException | SQLException e) {
                conn.rollback();
                if (e instanceof AppException ae) throw ae;
                throw new AppException(500, "Erreur SQL creation produit");
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new AppException(500, "Erreur connexion SQL");
        }

        auditService.log(userId, "CREATE", "PRODUIT", saved.getId(), "Creation produit " + saved.getCode());
        return saved;
    }

    public Produit update(int id, Produit data, Integer userId) {
        if (data != null && data.getQuantiteStock() != null && data.getQuantiteStock() < 0) {
            throw new AppException(400, "La quantité en stock ne peut pas être négative");
        }

        Produit saved;
        try (Connection conn = ds.getConnection()) {
            conn.setAutoCommit(false);
            try {
                Produit p = repo.findById(conn, id)
                        .orElseThrow(() -> new AppException(404, "Produit introuvable : " + id));

                if (data.getNom() != null && !data.getNom().isBlank()) {
                    p.setNom(data.getNom());
                }
                if (data.getDescription() != null) p.setDescription(data.getDescription());
                p.setCategorieId(data.getCategorieId());
                if (data.getPrixVente() != null) p.setPrixVente(data.getPrixVente());
                if (data.getTauxTva() != null) p.setTauxTva(data.getTauxTva());
                if (data.getGereEnStock() != null) p.setGereEnStock(data.getGereEnStock());
                if (data.getQuantiteStock() != null) p.setQuantiteStock(data.getQuantiteStock());
                if (data.getSeuilAlerte() != null) p.setSeuilAlerte(data.getSeuilAlerte());
                if (data.getActif() != null) p.setActif(data.getActif());
                p.setUpdatedAt(Instant.now());

                saved = repo.save(conn, p);
                conn.commit();
            } catch (RuntimeException | SQLException e) {
                conn.rollback();
                if (e instanceof AppException ae) throw ae;
                throw new AppException(500, "Erreur SQL mise a jour produit");
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new AppException(500, "Erreur connexion SQL");
        }

        auditService.log(userId, "UPDATE", "PRODUIT", saved.getId(), "Mise a jour produit " + saved.getCode());
        return saved;
    }

    public void deactivate(int id, Integer userId) {
        String code;
        try (Connection conn = ds.getConnection()) {
            conn.setAutoCommit(false);
            try {
                Produit p = repo.findById(conn, id)
                        .orElseThrow(() -> new AppException(404, "Produit introuvable : " + id));
                code = p.getCode();
                p.setActif(false);
                p.setUpdatedAt(Instant.now());
                repo.save(conn, p);
                conn.commit();
            } catch (RuntimeException | SQLException e) {
                conn.rollback();
                if (e instanceof AppException ae) throw ae;
                throw new AppException(500, "Erreur SQL desactivation produit");
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new AppException(500, "Erreur connexion SQL");
        }

        auditService.log(userId, "DEACTIVATE", "PRODUIT", id, "Desactivation produit " + code);
    }

    public void delete(int id, Integer userId) {
        Produit p = findById(id);

        if (repo.estCommande(id)) {
            auditService.log(
                    userId,
                    "DELETE_BLOCKED",
                    "PRODUIT",
                    id,
                    "Suppression refusée : produit " + p.getCode() + " (" + p.getNom() + ") déjà présent dans une commande"
            );
            throw new AppException(
                    409,
                    "Impossible de supprimer le produit " + p.getCode() + " : il est déjà lié à une commande"
            );
        }

        if (!repo.deleteById(id)) {
            throw new AppException(404, "Produit introuvable : " + id);
        }

        auditService.log(
                userId,
                "DELETE",
                "PRODUIT",
                id,
                String.format(
                        "Suppression produit %s (%s) | cat=%s prix=%s tva=%s stock=%s seuil=%s stockGere=%s",
                        p.getCode(),
                        p.getNom(),
                        p.getCategorieId(),
                        p.getPrixVente(),
                        p.getTauxTva(),
                        p.getQuantiteStock(),
                        p.getSeuilAlerte(),
                        p.getGereEnStock()
                )
        );
    }

    public List<Produit> getAlertesStockBas() {
        return repo.findAll().stream()
                .filter(p -> Boolean.TRUE.equals(p.getActif()))
                .filter(p -> Boolean.TRUE.equals(p.getGereEnStock()))
                .filter(p -> {
                    int seuil = (p.getSeuilAlerte() != null && p.getSeuilAlerte() > 0)
                            ? p.getSeuilAlerte()
                            : SEUIL_STOCK_BAS_DEFAUT;
                    int qte = p.getQuantiteStock() != null ? p.getQuantiteStock() : 0;
                    return qte < seuil;
                })
                .toList();
    }

    public BigDecimal calculerRemiseGrille(int quantite) {
        if (quantite > SEUIL_REMISE_GROS) {
            return REMISE_GROS_POURCENT;
        }
        return BigDecimal.ZERO;
    }

    public BigDecimal calculerPrixUnitaireAvecRemise(BigDecimal prixUnitaire, int quantite) {
        BigDecimal remisePct = calculerRemiseGrille(quantite);
        BigDecimal facteur = BigDecimal.ONE.subtract(
                remisePct.divide(new BigDecimal("100"), 4, RoundingMode.HALF_UP)
        );
        return prixUnitaire.multiply(facteur).setScale(2, RoundingMode.HALF_UP);
    }
}