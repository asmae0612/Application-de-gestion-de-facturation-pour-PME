package com.pme.repository;

import com.pme.domain.Client;
import com.pme.domain.Commande;
import com.pme.domain.Facture;
import com.pme.domain.Litige;
import com.pme.domain.Paiement;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class ClientRepository {

    private final DataSource ds;

    public ClientRepository(DataSource ds) {
        this.ds = ds;
    }

    public List<Client> findAll() {
        String sql = "SELECT * FROM client ORDER BY id DESC";
        List<Client> list = new ArrayList<>();
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapClient(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new RuntimeException("SQL findAll client", e);
        }
    }

    public Optional<Client> findById(int id) {
        String sql = "SELECT * FROM client WHERE id = ?";
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapClient(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new RuntimeException("SQL findById client", e);
        }
    }

    public Client insert(Connection c, Client cl) throws SQLException {
        String sql = """
            INSERT INTO client (code, type, nom, prenom, email, telephone, adresse, ville, pays, ice,
                                delai_paiement, remise, plafond_encours, actif, created_at)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            RETURNING id
            """;
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, cl.getCode());
            ps.setString(2, cl.getType());
            ps.setString(3, cl.getNom());
            ps.setString(4, cl.getPrenom());
            ps.setString(5, cl.getEmail());
            ps.setString(6, cl.getTelephone());
            ps.setString(7, cl.getAdresse());
            ps.setString(8, cl.getVille());
            ps.setString(9, cl.getPays());
            ps.setString(10, cl.getIce());
            ps.setInt(11, cl.getDelaiPaiement());
            ps.setBigDecimal(12, cl.getRemise());
            ps.setBigDecimal(13, cl.getPlafondEncours());
            ps.setBoolean(14, Boolean.TRUE.equals(cl.getActif()));
            ps.setTimestamp(15, Timestamp.valueOf(cl.getCreatedAt()));
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    cl.setId(rs.getInt("id"));
                }
            }
            return cl;
        }
    }

    public void updateCode(Connection c, int id, String code) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("UPDATE client SET code = ? WHERE id = ?")) {
            ps.setString(1, code);
            ps.setInt(2, id);
            ps.executeUpdate();
        }
    }

    public Client update(Client cl) {
        String sql = """
            UPDATE client SET type = ?, nom = ?, prenom = ?, email = ?, telephone = ?,
                  adresse = ?, ville = ?, pays = ?, ice = ?, delai_paiement = ?,
                  remise = ?, plafond_encours = ?, actif = ?
            WHERE id = ?
            """;
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, cl.getType());
            ps.setString(2, cl.getNom());
            ps.setString(3, cl.getPrenom());
            ps.setString(4, cl.getEmail());
            ps.setString(5, cl.getTelephone());
            ps.setString(6, cl.getAdresse());
            ps.setString(7, cl.getVille());
            ps.setString(8, cl.getPays());
            ps.setString(9, cl.getIce());
            ps.setInt(10, cl.getDelaiPaiement());
            ps.setBigDecimal(11, cl.getRemise());
            ps.setBigDecimal(12, cl.getPlafondEncours());
            ps.setBoolean(13, Boolean.TRUE.equals(cl.getActif()));
            ps.setInt(14, cl.getId());
            ps.executeUpdate();
            return cl;
        } catch (SQLException e) {
            throw new RuntimeException("SQL update client", e);
        }
    }

    public void deactivate(int id) {
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement("UPDATE client SET actif = false WHERE id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("SQL deactivate client", e);
        }
    }

    public List<Commande> findCommandesByClientId(int clientId) {
        String sql = "SELECT * FROM commande WHERE client_id = ? ORDER BY id DESC";
        List<Commande> list = new ArrayList<>();
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, clientId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Commande cmd = new Commande();
                    cmd.setId(rs.getInt("id"));
                    cmd.setClientId(rs.getInt("client_id"));
                    list.add(cmd);
                }
            }
            return list;
        } catch (SQLException e) {
            throw new RuntimeException("SQL commande client", e);
        }
    }

    public List<Facture> findFacturesByClientId(int clientId) {
        String sql = "SELECT * FROM facture WHERE client_id = ? ORDER BY id DESC";
        List<Facture> list = new ArrayList<>();
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, clientId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Facture f = new Facture();
                    f.setId(rs.getInt("id"));
                    f.setClientId(rs.getInt("client_id"));
                    list.add(f);
                }
            }
            return list;
        } catch (SQLException e) {
            throw new RuntimeException("SQL facture client", e);
        }
    }

    public List<Paiement> findPaiementsByClientId(int clientId) {
        String sql = """
            SELECT DISTINCT p.*
            FROM paiement p
            JOIN paiement_facture pf ON pf.paiement_id = p.id
            JOIN facture f ON f.id = pf.facture_id
            WHERE f.client_id = ?
            ORDER BY p.id DESC
            """;
        List<Paiement> list = new ArrayList<>();
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, clientId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Paiement p = new Paiement();
                    p.setId(rs.getInt("id"));
                    list.add(p);
                }
            }
            return list;
        } catch (SQLException e) {
            throw new RuntimeException("SQL paiement client", e);
        }
    }

    public List<Litige> findLitigesByClientId(int clientId) {
        String sql = """
            SELECT l.*
            FROM litige l
            JOIN facture f ON f.id = l.facture_id
            WHERE f.client_id = ?
            ORDER BY l.id DESC
            """;
        List<Litige> list = new ArrayList<>();
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, clientId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Litige l = new Litige();
                    l.setId(rs.getInt("id"));
                    l.setFactureId(rs.getInt("facture_id"));
                    list.add(l);
                }
            }
            return list;
        } catch (SQLException e) {
            throw new RuntimeException("SQL litige client", e);
        }
    }

    private Client mapClient(ResultSet rs) throws SQLException {
        Client cl = new Client();
        cl.setId(rs.getInt("id"));
        cl.setCode(rs.getString("code"));
        cl.setType(rs.getString("type"));
        cl.setNom(rs.getString("nom"));
        cl.setPrenom(rs.getString("prenom"));
        cl.setEmail(rs.getString("email"));
        cl.setTelephone(rs.getString("telephone"));
        cl.setAdresse(rs.getString("adresse"));
        cl.setVille(rs.getString("ville"));
        cl.setPays(rs.getString("pays"));
        cl.setIce(rs.getString("ice"));
        cl.setDelaiPaiement(rs.getInt("delai_paiement"));
        cl.setRemise(rs.getBigDecimal("remise"));
        cl.setPlafondEncours(rs.getBigDecimal("plafond_encours"));
        cl.setActif(rs.getBoolean("actif"));
        Timestamp ts = rs.getTimestamp("created_at");
        if (ts != null) {
            cl.setCreatedAt(ts.toLocalDateTime());
        }
        return cl;
    }
}