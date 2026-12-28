package com.pme.service;

import com.pme.domain.MouvementStock;
import com.pme.domain.Produit;
import com.pme.exception.AppException;
import com.pme.repository.ProduitRepository;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class ProduitService {

    private static final int SEUIL_STOCK_BAS_DEFAUT = 5;
    private static final int SEUIL_REMISE_GROS = 20;
    private static final BigDecimal REMISE_GROS_POURCENT = new BigDecimal("10");

    private final ProduitRepository repo;
    private final DataSource ds;
    private final AuditService auditService;
    private final StockService stockService;

    public ProduitService(ProduitRepository repo, DataSource ds, AuditService auditService,
                          StockService stockService) {
        this.stockService = stockService;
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

        int stockInitial = Boolean.TRUE.equals(p.getGereEnStock()) ? p.getQuantiteStock() : 0;
        if (stockInitial > 0) p.setQuantiteStock(0);

        Produit saved;
        try (Connection conn = ds.getConnection()) {
            conn.setAutoCommit(false);
            try {
                repo.save(conn, p);
                p.setCode(String.format("PRD-%03d", p.getId()));
                p.setUpdatedAt(Instant.now());
                saved = repo.save(conn, p);
                if (stockInitial > 0) {
                    MouvementStock entree = new MouvementStock();
                    entree.setProduitId(saved.getId());
                    entree.setNature("ENTREE");
                    entree.setQuantite(stockInitial);
                    entree.setCommentaire("Stock initial");
                    stockService.enregistrer(conn, entree);
                    saved = repo.findById(conn, saved.getId()).orElseThrow();
                }
                conn.commit();
            } catch (RuntimeException | SQLException e) {
                rollbackQuietly(conn);
                if (e instanceof AppException ae) throw ae;
                throw new AppException(500, "Erreur SQL creation produit");
            } finally {
                resetAutoCommitQuietly(conn);
            }
        } catch (SQLException e) {
            throw new AppException(500, "Erreur connexion SQL");
        }

        auditService.log(userId, "CREATE", "PRODUIT", saved.getId(), "Creation produit " + saved.getCode()
                + (stockInitial > 0 ? " | stock initial: " + stockInitial : ""));
        return saved;
    }

    public Produit update(int id, Produit data, Integer userId) {
        List<String> changements = new ArrayList<>();
        Produit saved;
        try (Connection conn = ds.getConnection()) {
            conn.setAutoCommit(false);
            try {
                Produit p = repo.findById(conn, id)
                        .orElseThrow(() -> new AppException(404, "Produit introuvable : " + id));

                String nom = p.getNom();
                String description = p.getDescription();
                Integer categorie = p.getCategorieId();
                BigDecimal prix = p.getPrixVente();
                BigDecimal tva = p.getTauxTva();
                Boolean gereEnStock = p.getGereEnStock();
                Integer seuil = p.getSeuilAlerte();
                Boolean actif = p.getActif();

                if (data.getNom() != null && !data.getNom().isBlank()) {
                    p.setNom(data.getNom());
                }
                if (data.getDescription() != null) p.setDescription(data.getDescription());
                p.setCategorieId(data.getCategorieId());
                if (data.getPrixVente() != null) p.setPrixVente(data.getPrixVente());
                if (data.getTauxTva() != null) p.setTauxTva(data.getTauxTva());
                if (data.getGereEnStock() != null) p.setGereEnStock(data.getGereEnStock());
                if (data.getSeuilAlerte() != null) p.setSeuilAlerte(data.getSeuilAlerte());
                if (data.getActif() != null) p.setActif(data.getActif());
                p.setUpdatedAt(Instant.now());

                noter(changements, "nom", nom, p.getNom());
                noter(changements, "description", description, p.getDescription());
                noter(changements, "categorie", categorie, p.getCategorieId());
                noter(changements, "prix", prix, p.getPrixVente());
                noter(changements, "tva", tva, p.getTauxTva());
                noter(changements, "gereEnStock", gereEnStock, p.getGereEnStock());
                noter(changements, "seuil", seuil, p.getSeuilAlerte());
                noter(changements, "actif", actif, p.getActif());

                saved = repo.save(conn, p);
                conn.commit();
            } catch (RuntimeException | SQLException e) {
                rollbackQuietly(conn);
                if (e instanceof AppException ae) throw ae;
                throw new AppException(500, "Erreur SQL mise a jour produit");
            } finally {
                resetAutoCommitQuietly(conn);
            }
        } catch (SQLException e) {
            throw new AppException(500, "Erreur connexion SQL");
        }

        auditService.log(userId, "UPDATE", "PRODUIT", saved.getId(), "Mise a jour produit " + saved.getCode()
                + (changements.isEmpty() ? " | aucun changement" : " | " + String.join(", ", changements)));
        return saved;
    }

    private static void noter(List<String> changements, String champ, Object ancien, Object nouveau) {
        boolean identique = ancien instanceof BigDecimal a && nouveau instanceof BigDecimal n
                ? a.compareTo(n) == 0
                : Objects.equals(ancien, nouveau);
        if (!identique) changements.add(champ + ": " + ancien + " -> " + nouveau);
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
                rollbackQuietly(conn);
                if (e instanceof AppException ae) throw ae;
                throw new AppException(500, "Erreur SQL desactivation produit");
            } finally {
                resetAutoCommitQuietly(conn);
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

        // Suppression logique : le produit reste en base et peut être restauré
        p.setActif(false);
        p.setUpdatedAt(Instant.now());
        repo.save(p);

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