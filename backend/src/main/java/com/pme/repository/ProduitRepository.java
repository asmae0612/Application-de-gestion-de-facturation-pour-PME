package com.pme.repository;

import com.pme.domain.Produit;
import com.pme.exception.AppException;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class ProduitRepository {

    private static final String SELECT_WITH_CATEGORIE = """
            SELECT p.id, p.code, p.nom, p.description, p.categorie_id,
                   c.nom AS categorie_nom,
                   p.prix_vente, p.taux_tva, p.gere_en_stock,
                   p.quantite_stock, p.seuil_alerte, p.actif,
                   p.created_at, p.updated_at
            FROM produit p
            LEFT JOIN categorie c ON c.id = p.categorie_id
            """;

    private final DataSource ds;

    public ProduitRepository(DataSource ds) {
        this.ds = ds;
    }

    public List<Produit> findAll() {
        String sql = SELECT_WITH_CATEGORIE + " ORDER BY p.id DESC";
        try (Connection conn = ds.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<Produit> list = new ArrayList<>();
            while (rs.next()) {
                list.add(mapProduit(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new AppException(500, "Erreur SQL produits");
        }
    }

    public Optional<Produit> findById(int id) {
        try (Connection conn = ds.getConnection()) {
            return findById(conn, id);
        } catch (SQLException e) {
            throw new AppException(500, "Erreur SQL produit " + id);
        }
    }

    public Optional<Produit> findById(Connection conn, int id) throws SQLException {
        String sql = SELECT_WITH_CATEGORIE + " WHERE p.id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapProduit(rs)) : Optional.empty();
            }
        }
    }

    public Produit save(Produit p) {
        try (Connection conn = ds.getConnection()) {
            return save(conn, p);
        } catch (SQLException e) {
            throw new AppException(500, "Erreur SQL sauvegarde produit");
        }
    }

    public Produit save(Connection conn, Produit p) throws SQLException {
        if (p.getId() == null) {
            String sql = """
                    INSERT INTO produit (code, nom, description, categorie_id, prix_vente, taux_tva,
                        gere_en_stock, quantite_stock, seuil_alerte, actif, created_at, updated_at)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) RETURNING id
                    """;
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                bindProduit(ps, p);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        p.setId(rs.getInt("id"));
                    }
                }
            }
        } else {
            String sql = """
                    UPDATE produit SET code=?, nom=?, description=?, categorie_id=?, prix_vente=?, taux_tva=?,
                        gere_en_stock=?, quantite_stock=COALESCE(quantite_stock, ?), seuil_alerte=?, actif=?, created_at=?, updated_at=?
                    WHERE id=?
                    """;
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                bindProduit(ps, p);
                ps.setInt(13, p.getId());
                ps.executeUpdate();
            }
        }
        return findById(conn, p.getId()).orElse(p);
    }

    public boolean estCommande(int produitId) {
        String sql = "SELECT EXISTS (SELECT 1 FROM commande_ligne WHERE produit_id = ?)";
        try (Connection conn = ds.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, produitId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getBoolean(1);
            }
        } catch (SQLException e) {
            if ("42P01".equals(e.getSQLState())) {
                throw new AppException(500, "Table commande_ligne introuvable : " + e.getMessage());
            }
            throw new AppException(500, "Erreur SQL verification commandes produit : " + e.getMessage());
        }
    }

    public boolean deleteById(int id) {
        String sql = "DELETE FROM produit WHERE id = ?";
        try (Connection conn = ds.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            if ("23503".equals(e.getSQLState())) {
                throw new AppException(409, "Impossible de supprimer ce produit (utilisé dans une commande ou autre document)");
            }
            throw new AppException(500, "Erreur SQL suppression produit");
        }
    }

    private void bindProduit(PreparedStatement ps, Produit p) throws SQLException {
        ps.setString(1, p.getCode());
        ps.setString(2, p.getNom());
        ps.setString(3, p.getDescription());
        ps.setObject(4, p.getCategorieId(), Types.INTEGER);
        ps.setBigDecimal(5, p.getPrixVente());
        ps.setBigDecimal(6, p.getTauxTva());
        ps.setObject(7, p.getGereEnStock(), Types.BOOLEAN);
        ps.setObject(8, p.getQuantiteStock(), Types.INTEGER);
        ps.setObject(9, p.getSeuilAlerte(), Types.INTEGER);
        ps.setObject(10, p.getActif(), Types.BOOLEAN);
        ps.setTimestamp(11, p.getCreatedAt() == null ? null : Timestamp.from(p.getCreatedAt()));
        ps.setTimestamp(12, p.getUpdatedAt() == null ? null : Timestamp.from(p.getUpdatedAt()));
    }

    private Produit mapProduit(ResultSet rs) throws SQLException {
        Produit p = new Produit();
        p.setId(rs.getInt("id"));
        p.setCode(rs.getString("code"));
        p.setNom(rs.getString("nom"));
        p.setDescription(rs.getString("description"));
        p.setCategorieId((Integer) rs.getObject("categorie_id"));
        p.setCategorieNom(rs.getString("categorie_nom"));
        p.setPrixVente(rs.getBigDecimal("prix_vente"));
        p.setTauxTva(rs.getBigDecimal("taux_tva"));
        p.setGereEnStock((Boolean) rs.getObject("gere_en_stock"));
        p.setQuantiteStock((Integer) rs.getObject("quantite_stock"));
        p.setSeuilAlerte((Integer) rs.getObject("seuil_alerte"));
        p.setActif((Boolean) rs.getObject("actif"));
        Timestamp cr = rs.getTimestamp("created_at");
        p.setCreatedAt(cr == null ? null : cr.toInstant());
        Timestamp up = rs.getTimestamp("updated_at");
        p.setUpdatedAt(up == null ? null : up.toInstant());
        return p;
    }
}