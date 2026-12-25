package com.pme.repository;

import com.pme.domain.BonLivraisonLigne;
import com.pme.exception.RepositoryException;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class BonLivraisonLigneRepository {

    private final DataSource dataSource;

    public BonLivraisonLigneRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    public List<BonLivraisonLigne> findByBon(int bonId) {
        String sql = """
                SELECT id, bon_livraison_id, commande_ligne_id, quantite_livree
                FROM bon_livraison_ligne
                WHERE bon_livraison_id = ?
                ORDER BY id
                """;
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, bonId);
            List<BonLivraisonLigne> list = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(map(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            throw new RepositoryException("Erreur de lecture des lignes du bon " + bonId, e);
        }
    }

    public BonLivraisonLigne save(BonLivraisonLigne ligne) {
        try (Connection c = dataSource.getConnection()) {
            return save(c, ligne);
        } catch (SQLException e) {
            throw new RepositoryException("Erreur de connexion (bon_livraison_ligne)", e);
        }
    }

    public BonLivraisonLigne save(Connection c, BonLivraisonLigne ligne) {
        if (ligne.getId() == null) {
            return insert(c, ligne);
        }
        return update(c, ligne);
    }

    private BonLivraisonLigne insert(Connection c, BonLivraisonLigne ligne) {
        String sql = """
                INSERT INTO bon_livraison_ligne (bon_livraison_id, commande_ligne_id, quantite_livree)
                VALUES (?, ?, ?)
                RETURNING id
                """;
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            bind(ps, ligne);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    ligne.setId(rs.getInt("id"));
                }
            }
            return ligne;
        } catch (SQLException e) {
            throw new RepositoryException("Erreur d'insertion dans bon_livraison_ligne", e);
        }
    }

    private BonLivraisonLigne update(Connection c, BonLivraisonLigne ligne) {
        String sql = """
                UPDATE bon_livraison_ligne
                SET bon_livraison_id = ?, commande_ligne_id = ?, quantite_livree = ?
                WHERE id = ?
                """;
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            bind(ps, ligne);
            ps.setInt(4, ligne.getId());
            ps.executeUpdate();
            return ligne;
        } catch (SQLException e) {
            throw new RepositoryException("Erreur de mise à jour dans bon_livraison_ligne", e);
        }
    }

    public Optional<BonLivraisonLigne> findById(Integer id) {
        try (Connection c = dataSource.getConnection()) {
            return findById(c, id);
        } catch (SQLException e) {
            throw new RepositoryException("Erreur de connexion (bon_livraison_ligne)", e);
        }
    }

    public Optional<BonLivraisonLigne> findById(Connection c, Integer id) {
        String sql = """
                SELECT id, bon_livraison_id, commande_ligne_id, quantite_livree
                FROM bon_livraison_ligne
                WHERE id = ?
                """;
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new RepositoryException("Erreur de lecture dans bon_livraison_ligne", e);
        }
    }

    public List<BonLivraisonLigne> findAll() {
        try (Connection c = dataSource.getConnection()) {
            return findAll(c);
        } catch (SQLException e) {
            throw new RepositoryException("Erreur de connexion (bon_livraison_ligne)", e);
        }
    }

    public List<BonLivraisonLigne> findAll(Connection c) {
        String sql = """
                SELECT id, bon_livraison_id, commande_ligne_id, quantite_livree
                FROM bon_livraison_ligne
                ORDER BY id
                """;
        List<BonLivraisonLigne> list = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(map(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new RepositoryException("Erreur de lecture dans bon_livraison_ligne", e);
        }
    }

    public boolean deleteById(Integer id) {
        try (Connection c = dataSource.getConnection()) {
            return deleteById(c, id);
        } catch (SQLException e) {
            throw new RepositoryException("Erreur de connexion (bon_livraison_ligne)", e);
        }
    }

    public boolean deleteById(Connection c, Integer id) {
        String sql = "DELETE FROM bon_livraison_ligne WHERE id = ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RepositoryException("Erreur de suppression dans bon_livraison_ligne", e);
        }
    }

    private void bind(PreparedStatement ps, BonLivraisonLigne ligne) throws SQLException {
        if (ligne.getBonLivraisonId() == null) {
            ps.setNull(1, Types.INTEGER);
        } else {
            ps.setInt(1, ligne.getBonLivraisonId());
        }
        if (ligne.getCommandeLigneId() == null) {
            ps.setNull(2, Types.INTEGER);
        } else {
            ps.setInt(2, ligne.getCommandeLigneId());
        }
        if (ligne.getQuantiteLivree() == null) {
            ps.setNull(3, Types.INTEGER);
        } else {
            ps.setInt(3, ligne.getQuantiteLivree());
        }
    }

    private BonLivraisonLigne map(ResultSet rs) throws SQLException {
        BonLivraisonLigne l = new BonLivraisonLigne();
        l.setId(rs.getInt("id"));
        int bonId = rs.getInt("bon_livraison_id");
        l.setBonLivraisonId(rs.wasNull() ? null : bonId);
        int cmdLigneId = rs.getInt("commande_ligne_id");
        l.setCommandeLigneId(rs.wasNull() ? null : cmdLigneId);
        int qte = rs.getInt("quantite_livree");
        l.setQuantiteLivree(rs.wasNull() ? null : qte);
        return l;
    }
}