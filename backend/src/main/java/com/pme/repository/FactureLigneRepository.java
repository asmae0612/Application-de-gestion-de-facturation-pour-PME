package com.pme.repository;

import com.pme.domain.FactureLigne;
import com.pme.exception.AppException;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class FactureLigneRepository {

    private final DataSource ds;

    public FactureLigneRepository(DataSource ds) {
        this.ds = ds;
    }

    public List<FactureLigne> findByFacture(int factureId) {
        try (Connection conn = ds.getConnection()) {
            return findByFacture(conn, factureId);
        } catch (SQLException e) {
            throw new AppException(500, "Erreur SQL lignes facture " + factureId);
        }
    }

    public List<FactureLigne> findByFacture(Connection conn, int factureId) throws SQLException {
        String sql = "SELECT * FROM facture_ligne WHERE facture_id = ? ORDER BY id";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, factureId);
            try (ResultSet rs = ps.executeQuery()) {
                List<FactureLigne> list = new ArrayList<>();
                while (rs.next()) list.add(mapLigne(rs));
                return list;
            }
        }
    }

    public Optional<FactureLigne> findById(Connection conn, int id) throws SQLException {
        String sql = "SELECT * FROM facture_ligne WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapLigne(rs)) : Optional.empty();
            }
        }
    }

    public FactureLigne save(Connection conn, FactureLigne l) throws SQLException {
        if (l.getId() == null) {
            String sql = """
                    INSERT INTO facture_ligne (facture_id, produit_id, service_id, designation,
                        quantite, prix_unitaire, remise, taux_tva, total_ht)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?) RETURNING id
                    """;
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                bindLigne(ps, l);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) l.setId(rs.getInt("id"));
                }
            }
        } else {
            String sql = """
                    UPDATE facture_ligne SET facture_id=?, produit_id=?, service_id=?, designation=?,
                        quantite=?, prix_unitaire=?, remise=?, taux_tva=?, total_ht=?
                    WHERE id=?
                    """;
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                bindLigne(ps, l);
                ps.setInt(10, l.getId());
                ps.executeUpdate();
            }
        }
        return l;
    }

    public void supprimer(Connection conn, int id) throws SQLException {
        String sql = "DELETE FROM facture_ligne WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    private void bindLigne(PreparedStatement ps, FactureLigne l) throws SQLException {
        ps.setInt(1, l.getFactureId());
        ps.setObject(2, l.getProduitId(), Types.INTEGER);
        ps.setObject(3, l.getServiceId(), Types.INTEGER);
        ps.setString(4, l.getDesignation());
        ps.setInt(5, l.getQuantite());
        ps.setBigDecimal(6, l.getPrixUnitaire());
        ps.setBigDecimal(7, l.getRemise() == null ? BigDecimal.ZERO : l.getRemise());
        ps.setBigDecimal(8, l.getTauxTva());
        ps.setBigDecimal(9, l.getTotalHt() == null ? BigDecimal.ZERO : l.getTotalHt());
    }

    private FactureLigne mapLigne(ResultSet rs) throws SQLException {
        FactureLigne l = new FactureLigne();
        l.setId(rs.getInt("id"));
        l.setFactureId(rs.getInt("facture_id"));
        l.setProduitId((Integer) rs.getObject("produit_id"));
        l.setServiceId((Integer) rs.getObject("service_id"));
        l.setDesignation(rs.getString("designation"));
        l.setQuantite(rs.getInt("quantite"));
        l.setPrixUnitaire(rs.getBigDecimal("prix_unitaire"));
        l.setRemise(rs.getBigDecimal("remise"));
        l.setTauxTva(rs.getBigDecimal("taux_tva"));
        l.setTotalHt(rs.getBigDecimal("total_ht"));
        return l;
    }
}