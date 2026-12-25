package com.pme.repository;

import com.pme.domain.MouvementStock;
import com.pme.exception.RepositoryException;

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

public class MouvementStockRepository {

    private final DataSource ds;

    public MouvementStockRepository(DataSource ds) {
        this.ds = ds;
    }

    public List<MouvementStock> findByProduit(int produitId) {
        String sql = """
                SELECT id, produit_id, date_mouvement, nature, quantite, reference_type, reference_id, commentaire
                FROM mouvement_stock
                WHERE produit_id = ?
                ORDER BY date_mouvement DESC, id DESC
                """;
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, produitId);
            try (ResultSet rs = ps.executeQuery()) {
                List<MouvementStock> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(map(rs));
                }
                return list;
            }
        } catch (SQLException e) {
            throw new RepositoryException("SQL findByProduit mouvement_stock", e);
        }
    }

    public Optional<MouvementStock> findById(int id) {
        String sql = """
                SELECT id, produit_id, date_mouvement, nature, quantite, reference_type, reference_id, commentaire
                FROM mouvement_stock
                WHERE id = ?
                """;
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new RepositoryException("SQL findById mouvement_stock", e);
        }
    }

    public MouvementStock save(Connection c, MouvementStock m) throws SQLException {
        String sql = """
                INSERT INTO mouvement_stock (produit_id, date_mouvement, nature, quantite, reference_type, reference_id, commentaire)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                RETURNING id
                """;
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setObject(1, m.getProduitId(), Types.INTEGER);
            ps.setTimestamp(2, m.getDateMouvement() == null ? null : Timestamp.valueOf(m.getDateMouvement()));
            ps.setString(3, m.getNature());
            ps.setObject(4, m.getQuantite(), Types.INTEGER);
            ps.setString(5, m.getReferenceType());
            ps.setObject(6, m.getReferenceId(), Types.INTEGER);
            ps.setString(7, m.getCommentaire());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    m.setId(rs.getInt("id"));
                }
            }
            return m;
        }
    }
    public List<MouvementStock> findAll() {
        String sql = """
                SELECT id, produit_id, date_mouvement, nature, quantite, reference_type, reference_id, commentaire
                FROM mouvement_stock
                ORDER BY date_mouvement DESC, id DESC
                """;
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<MouvementStock> list = new ArrayList<>();
            while (rs.next()) {
                list.add(map(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new RepositoryException("SQL findAll mouvement_stock", e);
        }
    }

    private MouvementStock map(ResultSet rs) throws SQLException {
        MouvementStock m = new MouvementStock();
        m.setId(rs.getInt("id"));
        m.setProduitId((Integer) rs.getObject("produit_id"));
        Timestamp ts = rs.getTimestamp("date_mouvement");
        m.setDateMouvement(ts == null ? null : ts.toLocalDateTime());
        m.setNature(rs.getString("nature"));
        m.setQuantite((Integer) rs.getObject("quantite"));
        m.setReferenceType(rs.getString("reference_type"));
        m.setReferenceId((Integer) rs.getObject("reference_id"));
        m.setCommentaire(rs.getString("commentaire"));
        return m;
    }
}