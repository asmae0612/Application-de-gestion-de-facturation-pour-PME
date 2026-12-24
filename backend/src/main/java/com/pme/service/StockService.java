package com.pme.service;

import com.pme.domain.MouvementStock;
import com.pme.exception.AppException;
import com.pme.exception.RepositoryException;
import com.pme.orm.Transaction;
import com.pme.repository.MouvementStockRepository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

public class StockService {

    private static final Set<String> NATURES = Set.of("ENTREE", "SORTIE", "RETOUR", "AJUSTEMENT");

    private final MouvementStockRepository repo;
    private final DataSource ds;
    private final AuditService audit;

    public StockService(MouvementStockRepository repo, DataSource ds, AuditService audit) {
        this.repo = repo;
        this.ds = ds;
        this.audit = audit;
    }

    public List<MouvementStock> historique(Integer produitId) {
        return produitId == null ? repo.findAll() : repo.findByProduit(produitId);
    }

    // Appelé par le controller : une transaction + une trace d'audit
    public MouvementStock enregistrer(MouvementStock m, Integer userId) {
        MouvementStock saved = Transaction.run(ds, conn -> enregistrer(conn, m));
        audit.log(userId, "MOUVEMENT_STOCK", "PRODUIT", saved.getProduitId(),
                saved.getNature() + " " + saved.getQuantite());
        return saved;
    }

    // Appelé aussi par LivraisonService, dans SA transaction (même connexion)
    public MouvementStock enregistrer(Connection conn, MouvementStock m) {
        verifier(m);
        verifierProduit(conn, m.getProduitId());

        int variation = switch (m.getNature()) {
            case "SORTIE" -> -m.getQuantite();
            default -> m.getQuantite(); // ENTREE, RETOUR, AJUSTEMENT (déjà signé)
        };

        if (modifierStock(conn, m.getProduitId(), variation) == 0) {
            throw new AppException(400, "Stock insuffisant pour le produit " + m.getProduitId());
        }

        m.setId(null);
        m.setDateMouvement(LocalDateTime.now());
        return repo.save(conn, m);
    }

    private void verifier(MouvementStock m) {
        if (m.getProduitId() == null) throw new AppException(400, "produitId obligatoire");
        if (m.getNature() == null || !NATURES.contains(m.getNature()))
            throw new AppException(400, "Nature invalide : ENTREE, SORTIE, RETOUR ou AJUSTEMENT");
        if (m.getQuantite() == null) throw new AppException(400, "Quantité obligatoire");
        if ("AJUSTEMENT".equals(m.getNature())) {
            if (m.getQuantite() == 0) throw new AppException(400, "Un ajustement ne peut pas valoir 0");
        } else if (m.getQuantite() <= 0) {
            throw new AppException(400, "La quantité doit être positive");
        }
    }

    // Le produit existe-t-il et est-il géré en stock ?
    private void verifierProduit(Connection conn, int produitId) {
        String sql = "SELECT gere_en_stock FROM produit WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, produitId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new AppException(404, "Produit introuvable : " + produitId);
                if (!rs.getBoolean(1)) throw new AppException(400, "Ce produit n'est pas géré en stock");
            }
        } catch (SQLException e) {
            throw new RepositoryException("Erreur de lecture du produit", e);
        }
    }

    // Une seule requête atomique : pas de stock négatif, même avec 2 requêtes simultanées
    private int modifierStock(Connection conn, int produitId, int variation) {
        String sql = "UPDATE produit SET quantite_stock = quantite_stock + ?, updated_at = now() "
                + "WHERE id = ? AND quantite_stock + ? >= 0";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, variation);
            ps.setInt(2, produitId);
            ps.setInt(3, variation);
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw new RepositoryException("Erreur de mise à jour du stock", e);
        }
    }
}