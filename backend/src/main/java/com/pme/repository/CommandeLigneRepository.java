package com.pme.repository;

import com.pme.domain.CommandeLigne;
import com.pme.exception.AppException;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class CommandeLigneRepository {

    private final DataSource ds;

    public CommandeLigneRepository(DataSource ds) {
        this.ds = ds;
    }

    public List<CommandeLigne> findByCommande(int commandeId) {
        try (Connection conn = ds.getConnection()) {
            return findByCommande(conn, commandeId);
        } catch (SQLException e) {
            throw new AppException(500, "Erreur SQL lignes commande " + commandeId);
        }
    }

    public List<CommandeLigne> findByCommande(Connection conn, int commandeId) throws SQLException {
        String sql = "SELECT * FROM commande_ligne WHERE commande_id = ? ORDER BY id";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, commandeId);
            try (ResultSet rs = ps.executeQuery()) {
                List<CommandeLigne> list = new ArrayList<>();
                while (rs.next()) list.add(mapLigne(rs));
                return list;
            }
        }
    }

    public Optional<CommandeLigne> findById(Connection conn, int id) throws SQLException {
        String sql = "SELECT * FROM commande_ligne WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapLigne(rs)) : Optional.empty();
            }
        }
    }

    public CommandeLigne save(Connection conn, CommandeLigne l) throws SQLException {
        if (l.getId() == null) {
            String sql = """
                    INSERT INTO commande_ligne (commande_id, produit_id, service_id, designation,
                        quantite_commandee, quantite_livree, prix_unitaire, remise, taux_tva, total_ht, etat)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) RETURNING id
                    """;
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                bindLigne(ps, l);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) l.setId(rs.getInt("id"));
                }
            }
        } else {
            String sql = """
                    UPDATE commande_ligne SET commande_id=?, produit_id=?, service_id=?, designation=?,
                        quantite_commandee=?, quantite_livree=?, prix_unitaire=?, remise=?, taux_tva=?, total_ht=?, etat=?
                    WHERE id=?
                    """;
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                bindLigne(ps, l);
                ps.setInt(12, l.getId());
                ps.executeUpdate();
            }
        }
        return l;
    }

    public void deleteById(Connection conn, int id) throws SQLException {
        String sql = "DELETE FROM commande_ligne WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    private void bindLigne(PreparedStatement ps, CommandeLigne l) throws SQLException {
        ps.setInt(1, l.getCommandeId());
        ps.setObject(2, l.getProduitId(), Types.INTEGER);
        ps.setObject(3, l.getServiceId(), Types.INTEGER);
        ps.setString(4, l.getDesignation());
        ps.setInt(5, l.getQuantiteCommandee());
        ps.setInt(6, l.getQuantiteLivree() == null ? 0 : l.getQuantiteLivree());
        ps.setBigDecimal(7, l.getPrixUnitaire());
        ps.setBigDecimal(8, l.getRemise());
        ps.setBigDecimal(9, l.getTauxTva());
        ps.setBigDecimal(10, l.getTotalHt());
        ps.setString(11, l.getEtat());
    }

    private CommandeLigne mapLigne(ResultSet rs) throws SQLException {
        CommandeLigne l = new CommandeLigne();
        l.setId(rs.getInt("id"));
        l.setCommandeId(rs.getInt("commande_id"));
        l.setProduitId((Integer) rs.getObject("produit_id"));
        l.setServiceId((Integer) rs.getObject("service_id"));
        l.setDesignation(rs.getString("designation"));
        l.setQuantiteCommandee(rs.getInt("quantite_commandee"));
        l.setQuantiteLivree((Integer) rs.getObject("quantite_livree"));
        l.setPrixUnitaire(rs.getBigDecimal("prix_unitaire"));
        l.setRemise(rs.getBigDecimal("remise"));
        l.setTauxTva(rs.getBigDecimal("taux_tva"));
        l.setTotalHt(rs.getBigDecimal("total_ht"));
        l.setEtat(rs.getString("etat"));
        return l;
    }
}