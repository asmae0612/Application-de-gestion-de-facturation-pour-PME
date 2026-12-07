package com.pme.repository;

import com.pme.domain.Paiement;
import com.pme.exception.RepositoryException;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class PaiementRepository {
    private final DataSource ds;

    public PaiementRepository(DataSource ds) {
        this.ds = ds;
    }

    public Paiement inserer(Connection conn, Paiement p) {
        String sql = """
            INSERT INTO paiement (reference, client_id, date_paiement, mode_paiement, montant, notes)
            VALUES (?, ?, ?, ?, ?, ?)
            RETURNING id, created_at
            """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, p.getReference());
            ps.setInt(2, p.getClientId());
            ps.setDate(3, Date.valueOf(p.getDatePaiement()));
            ps.setString(4, p.getModePaiement());
            ps.setBigDecimal(5, p.getMontant());
            ps.setString(6, p.getNotes());

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    p.setId(rs.getInt("id"));
                    Timestamp ts = rs.getTimestamp("created_at");
                    if (ts != null) {
                        p.setCreatedAt(ts.toLocalDateTime());
                    }
                }
            }
            return p;
        } catch (SQLException e) {
            throw new RepositoryException("Erreur lors de l'insertion du paiement", e);
        }
    }

    public List<Paiement> listerTous() {
        String sql = "SELECT * FROM paiement ORDER BY date_paiement DESC, id DESC";
        try (Connection conn = ds.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            List<Paiement> list = new ArrayList<>();
            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new RepositoryException("Erreur lors de la liste des paiements", e);
        }
    }

    public List<Paiement> listerParClient(int clientId) {
        String sql = "SELECT * FROM paiement WHERE client_id = ? ORDER BY date_paiement DESC, id DESC";
        try (Connection conn = ds.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, clientId);
            try (ResultSet rs = ps.executeQuery()) {
                List<Paiement> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
                return list;
            }
        } catch (SQLException e) {
            throw new RepositoryException("Erreur lors de la liste des paiements du client", e);
        }
    }

    public Optional<Paiement> trouverParId(int id) {
        String sql = "SELECT * FROM paiement WHERE id = ?";
        try (Connection conn = ds.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new RepositoryException("Erreur lors de la recherche du paiement", e);
        }
    }

    private Paiement mapRow(ResultSet rs) throws SQLException {
        Paiement p = new Paiement();
        p.setId(rs.getInt("id"));
        p.setReference(rs.getString("reference"));
        p.setClientId(rs.getInt("client_id"));
        Date dp = rs.getDate("date_paiement");
        if (dp != null) p.setDatePaiement(dp.toLocalDate());
        p.setModePaiement(rs.getString("mode_paiement"));
        p.setMontant(rs.getBigDecimal("montant"));
        p.setNotes(rs.getString("notes"));
        Timestamp ts = rs.getTimestamp("created_at");
        if (ts != null) p.setCreatedAt(ts.toLocalDateTime());
        return p;
    }
}