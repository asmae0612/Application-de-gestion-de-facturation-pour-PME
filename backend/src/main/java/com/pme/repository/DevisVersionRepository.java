package com.pme.repository;

import com.pme.domain.DevisVersion;
import com.pme.exception.AppException;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class DevisVersionRepository {

    private final DataSource ds;

    public DevisVersionRepository(DataSource ds) {
        this.ds = ds;
    }

    public List<DevisVersion> findByDevis(int devisId) {
        String sql = "SELECT * FROM devis_version WHERE devis_id = ? ORDER BY numero_version DESC, id DESC";
        try (Connection conn = ds.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, devisId);
            try (ResultSet rs = ps.executeQuery()) {
                List<DevisVersion> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(map(rs));
                }
                return list;
            }
        } catch (SQLException e) {
            throw new AppException(500, "Erreur SQL versions devis");
        }
    }

    public Optional<DevisVersion> findByDevisAndNumero(int devisId, int numeroVersion) {
        String sql = "SELECT * FROM devis_version WHERE devis_id = ? AND numero_version = ?";
        try (Connection conn = ds.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, devisId);
            ps.setInt(2, numeroVersion);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new AppException(500, "Erreur SQL version devis");
        }
    }

    public int nextNumeroVersion(Connection conn, int devisId) throws SQLException {
        String sql = "SELECT COALESCE(MAX(numero_version), 0) + 1 FROM devis_version WHERE devis_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, devisId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 1;
            }
        }
    }

    public DevisVersion save(Connection conn, DevisVersion v) throws SQLException {
        String sql = """
            INSERT INTO devis_version (devis_id, numero_version, contenu, total_ttc, motif, created_at)
            VALUES (?, ?, ?::jsonb, ?, ?, ?) RETURNING id
            """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, v.getDevisId());
            ps.setInt(2, v.getNumeroVersion());
            ps.setString(3, v.getContenu() == null ? "{}" : v.getContenu());
            ps.setBigDecimal(4, v.getTotalTtc());
            ps.setString(5, v.getMotif());
            ps.setTimestamp(6, v.getCreatedAt() == null ? null : Timestamp.valueOf(v.getCreatedAt()));
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    v.setId(rs.getInt("id"));
                }
            }
        }
        return v;
    }

    private DevisVersion map(ResultSet rs) throws SQLException {
        DevisVersion v = new DevisVersion();
        v.setId(rs.getInt("id"));
        v.setDevisId(rs.getInt("devis_id"));
        v.setNumeroVersion(rs.getInt("numero_version"));
        v.setContenu(rs.getString("contenu"));
        v.setTotalTtc(rs.getBigDecimal("total_ttc"));
        v.setMotif(rs.getString("motif"));
        Timestamp ts = rs.getTimestamp("created_at");
        v.setCreatedAt(ts == null ? null : ts.toLocalDateTime());
        return v;
    }
}