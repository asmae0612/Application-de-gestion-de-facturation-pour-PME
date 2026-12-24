package com.pme.repository;

import com.pme.domain.DevisLigne;
import com.pme.exception.AppException;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

public class DevisLigneRepository {

    private final DataSource ds;

    public DevisLigneRepository(DataSource ds) {
        this.ds = ds;
    }

    public List<DevisLigne> findByDevis(int devisId) {
        String sql = "SELECT * FROM devis_ligne WHERE devis_id = ? ORDER BY id";
        try (Connection conn = ds.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, devisId);
            try (ResultSet rs = ps.executeQuery()) {
                List<DevisLigne> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(mapLigne(rs));
                }
                return list;
            }
        } catch (SQLException e) {
            throw new AppException(500, "Erreur SQL lignes devis");
        }
    }

    public void save(Connection conn, DevisLigne l) throws SQLException {
        if (l.getId() == null) {
            String sql = """
                    INSERT INTO devis_ligne (devis_id, produit_id, service_id, designation,
                        quantite, prix_unitaire, remise, taux_tva, total_ht)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?) RETURNING id
                    """;
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                bindLigne(ps, l);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        l.setId(rs.getInt("id"));
                    }
                }
            }
        } else {
            String sql = """
                    UPDATE devis_ligne SET devis_id=?, produit_id=?, service_id=?, designation=?,
                        quantite=?, prix_unitaire=?, remise=?, taux_tva=?, total_ht=?
                    WHERE id=?
                    """;
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                bindLigne(ps, l);
                ps.setInt(10, l.getId());
                ps.executeUpdate();
            }
        }
    }

    public void deleteByDevis(Connection conn, int devisId) throws SQLException {
        String sql = "DELETE FROM devis_ligne WHERE devis_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, devisId);
            ps.executeUpdate();
        }
    }

    private void bindLigne(PreparedStatement ps, DevisLigne l) throws SQLException {
        ps.setInt(1, l.getDevisId());
        ps.setObject(2, l.getProduitId(), Types.INTEGER);
        ps.setObject(3, l.getServiceId(), Types.INTEGER);
        ps.setString(4, l.getDesignation());
        ps.setObject(5, l.getQuantite(), Types.INTEGER);
        ps.setBigDecimal(6, l.getPrixUnitaire());
        ps.setBigDecimal(7, l.getRemise());
        ps.setBigDecimal(8, l.getTauxTva());
        ps.setBigDecimal(9, l.getTotalHt());
    }

    private DevisLigne mapLigne(ResultSet rs) throws SQLException {
        DevisLigne l = new DevisLigne();
        l.setId(rs.getInt("id"));
        l.setDevisId(rs.getInt("devis_id"));
        l.setProduitId((Integer) rs.getObject("produit_id"));
        l.setServiceId((Integer) rs.getObject("service_id"));
        l.setDesignation(rs.getString("designation"));
        l.setQuantite((Integer) rs.getObject("quantite"));
        l.setPrixUnitaire(rs.getBigDecimal("prix_unitaire"));
        l.setRemise(rs.getBigDecimal("remise"));
        l.setTauxTva(rs.getBigDecimal("taux_tva"));
        l.setTotalHt(rs.getBigDecimal("total_ht"));
        return l;
    }
}