package com.pme.repository;

import com.pme.domain.AdresseClient;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class AdresseClientRepository {

    private final DataSource ds;

    public AdresseClientRepository(DataSource ds) {
        this.ds = ds;
    }

    public List<AdresseClient> findByClientId(int clientId) {
        String sql = """
            SELECT id, client_id, type, libelle, rue, ville, code_postal, pays, par_defaut
            FROM adresse_client
            WHERE client_id = ?
            ORDER BY par_defaut DESC, id ASC
            """;
        List<AdresseClient> list = new ArrayList<>();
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
            throw new RuntimeException("SQL findByClientId adresse_client", e);
        }
    }

    public Optional<AdresseClient> findById(int id) {
        String sql = """
            SELECT id, client_id, type, libelle, rue, ville, code_postal, pays, par_defaut
            FROM adresse_client
            WHERE id = ?
            """;
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new RuntimeException("SQL findById adresse_client", e);
        }
    }

    public AdresseClient save(AdresseClient a) {
        if (a.getId() == null) {
            String sql = """
                INSERT INTO adresse_client (client_id, type, libelle, rue, ville, code_postal, pays, par_defaut)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                RETURNING id
                """;
            try (Connection c = ds.getConnection();
                 PreparedStatement ps = c.prepareStatement(sql)) {
                bind(ps, a);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        a.setId(rs.getInt("id"));
                    }
                }
                return a;
            } catch (SQLException e) {
                throw new RuntimeException("SQL insert adresse_client", e);
            }
        }
        return update(a);
    }
    public AdresseClient insert(Connection conn, AdresseClient a) throws SQLException {
        String sql = """
        INSERT INTO adresse_client (client_id, type, libelle, rue, ville, code_postal, pays, par_defaut)
        VALUES (?, ?, ?, ?, ?, ?, ?, ?)
        RETURNING id
        """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, a.getClientId());
            ps.setString(2, a.getType());
            ps.setString(3, a.getLibelle());
            ps.setString(4, a.getRue());
            ps.setString(5, a.getVille());
            ps.setString(6, a.getCodePostal());
            ps.setString(7, a.getPays());
            ps.setBoolean(8, Boolean.TRUE.equals(a.getParDefaut()));
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    a.setId(rs.getInt("id"));
                }
            }
            return a;
        }
    }

    public AdresseClient update(AdresseClient a) {
        String sql = """
            UPDATE adresse_client
            SET client_id = ?, type = ?, libelle = ?, rue = ?, ville = ?, code_postal = ?, pays = ?, par_defaut = ?
            WHERE id = ?
            """;
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            bind(ps, a);
            ps.setInt(9, a.getId());
            ps.executeUpdate();
            return a;
        } catch (SQLException e) {
            throw new RuntimeException("SQL update adresse_client", e);
        }
    }

    public void deleteById(int id) {
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM adresse_client WHERE id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("SQL delete adresse_client", e);
        }
    }

    private void bind(PreparedStatement ps, AdresseClient a) throws SQLException {
        ps.setInt(1, a.getClientId());
        ps.setString(2, a.getType() != null ? a.getType() : "FACTURATION");
        ps.setString(3, a.getLibelle());
        ps.setString(4, a.getRue());
        ps.setString(5, a.getVille());
        ps.setString(6, a.getCodePostal());
        ps.setString(7, a.getPays() != null ? a.getPays() : "Maroc");
        ps.setBoolean(8, Boolean.TRUE.equals(a.getParDefaut()));
    }

    private AdresseClient map(ResultSet rs) throws SQLException {
        AdresseClient a = new AdresseClient();
        a.setId(rs.getInt("id"));
        a.setClientId(rs.getInt("client_id"));
        a.setType(rs.getString("type"));
        a.setLibelle(rs.getString("libelle"));
        a.setRue(rs.getString("rue"));
        a.setVille(rs.getString("ville"));
        a.setCodePostal(rs.getString("code_postal"));
        a.setPays(rs.getString("pays"));
        a.setParDefaut(rs.getBoolean("par_defaut"));
        return a;
    }
}