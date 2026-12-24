package com.pme.repository;

import com.pme.domain.ContactClient;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class ContactClientRepository {

    private final DataSource ds;

    public ContactClientRepository(DataSource ds) {
        this.ds = ds;
    }

    public List<ContactClient> findByClientId(int clientId) {
        String sql = "SELECT * FROM contact_client WHERE client_id = ? ORDER BY principal DESC, id ASC";
        List<ContactClient> list = new ArrayList<>();
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, clientId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(map(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            throw new RuntimeException("SQL findByClientId contact_client", e);
        }
    }

    public Optional<ContactClient> findById(int id) {
        String sql = "SELECT * FROM contact_client WHERE id = ?";
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new RuntimeException("SQL findById contact_client", e);
        }
    }

    public void clearPrincipal(Connection c, int clientId, Integer excludeId) throws SQLException {
        String sql = excludeId == null
                ? "UPDATE contact_client SET principal = false WHERE client_id = ?"
                : "UPDATE contact_client SET principal = false WHERE client_id = ? AND id <> ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, clientId);
            if (excludeId != null) {
                ps.setInt(2, excludeId);
            }
            ps.executeUpdate();
        }
    }

    public ContactClient insert(Connection c, ContactClient ct) throws SQLException {
        String sql = """
            INSERT INTO contact_client (client_id, nom, prenom, fonction, email, telephone, principal)
            VALUES (?, ?, ?, ?, ?, ?, ?)
            RETURNING id
            """;
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, ct.getClientId());
            ps.setString(2, ct.getNom());
            ps.setString(3, ct.getPrenom());
            ps.setString(4, ct.getFonction());
            ps.setString(5, ct.getEmail());
            ps.setString(6, ct.getTelephone());
            ps.setBoolean(7, Boolean.TRUE.equals(ct.getPrincipal()));
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    ct.setId(rs.getInt("id"));
                }
            }
            return ct;
        }
    }

    public ContactClient update(Connection c, ContactClient ct) throws SQLException {
        String sql = """
            UPDATE contact_client SET nom = ?, prenom = ?, fonction = ?, email = ?, telephone = ?, principal = ?
            WHERE id = ?
            """;
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, ct.getNom());
            ps.setString(2, ct.getPrenom());
            ps.setString(3, ct.getFonction());
            ps.setString(4, ct.getEmail());
            ps.setString(5, ct.getTelephone());
            ps.setBoolean(6, Boolean.TRUE.equals(ct.getPrincipal()));
            ps.setInt(7, ct.getId());
            ps.executeUpdate();
            return ct;
        }
    }

    public void deleteById(int id) {
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM contact_client WHERE id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("SQL delete contact_client", e);
        }
    }

    private ContactClient map(ResultSet rs) throws SQLException {
        ContactClient ct = new ContactClient();
        ct.setId(rs.getInt("id"));
        ct.setClientId(rs.getInt("client_id"));
        ct.setNom(rs.getString("nom"));
        ct.setPrenom(rs.getString("prenom"));
        ct.setFonction(rs.getString("fonction"));
        ct.setEmail(rs.getString("email"));
        ct.setTelephone(rs.getString("telephone"));
        ct.setPrincipal(rs.getBoolean("principal"));
        return ct;
    }
}