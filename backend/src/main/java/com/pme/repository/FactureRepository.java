package com.pme.repository;

import com.pme.domain.Facture;
import com.pme.exception.AppException;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class FactureRepository {

    private final DataSource ds;

    public FactureRepository(DataSource ds) {
        this.ds = ds;
    }

    public List<Facture> findAll() {
        String sql = "SELECT * FROM facture ORDER BY id DESC";
        try (Connection conn = ds.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<Facture> list = new ArrayList<>();
            while (rs.next()) list.add(mapFacture(rs));
            return list;
        } catch (SQLException e) {
            throw new AppException(500, "Erreur SQL factures");
        }
    }

    public Optional<Facture> findById(int id) {
        try (Connection conn = ds.getConnection()) {
            return findById(conn, id);
        } catch (SQLException e) {
            throw new AppException(500, "Erreur SQL facture " + id);
        }
    }

    public Optional<Facture> findById(Connection conn, int id) throws SQLException {
        String sql = "SELECT * FROM facture WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapFacture(rs)) : Optional.empty();
            }
        }
    }

    public List<Facture> findByStatut(String statut) {
        String sql = "SELECT * FROM facture WHERE UPPER(statut) = UPPER(?) ORDER BY id DESC";
        try (Connection conn = ds.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, statut);
            try (ResultSet rs = ps.executeQuery()) {
                List<Facture> list = new ArrayList<>();
                while (rs.next()) list.add(mapFacture(rs));
                return list;
            }
        } catch (SQLException e) {
            throw new AppException(500, "Erreur SQL factures par statut");
        }
    }

    public Optional<Facture> findActiveByCommande(Connection conn, int commandeId) throws SQLException {
        String sql = "SELECT * FROM facture WHERE commande_id = ? AND statut <> 'ANNULEE' LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, commandeId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapFacture(rs)) : Optional.empty();
            }
        }
    }

    public List<Facture> findCreances() {
        String sql = """
                SELECT * FROM facture
                WHERE statut IN ('VALIDEE', 'PARTIELLEMENT_PAYEE', 'EN_RETARD')
                ORDER BY date_echeance ASC NULLS LAST, id DESC
                """;
        try (Connection conn = ds.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<Facture> list = new ArrayList<>();
            while (rs.next()) list.add(mapFacture(rs));
            return list;
        } catch (SQLException e) {
            throw new AppException(500, "Erreur SQL créances");
        }
    }

    public Facture save(Connection conn, Facture f) throws SQLException {
        if (f.getId() == null) {
            String sql = """
                    INSERT INTO facture (numero, commande_id, client_id, date_emission, date_echeance,
                        statut, total_ht, total_tva, total_ttc, montant_paye)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?) RETURNING id
                    """;
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                bindFacture(ps, f);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) f.setId(rs.getInt("id"));
                }
            }
        } else {
            String sql = """
                    UPDATE facture SET numero=?, commande_id=?, client_id=?, date_emission=?, date_echeance=?,
                        statut=?, total_ht=?, total_tva=?, total_ttc=?, montant_paye=?
                    WHERE id=?
                    """;
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                bindFacture(ps, f);
                ps.setInt(11, f.getId());
                ps.executeUpdate();
            }
        }
        return f;
    }

    private void bindFacture(PreparedStatement ps, Facture f) throws SQLException {
        ps.setString(1, f.getNumero());
        ps.setObject(2, f.getCommandeId(), Types.INTEGER);
        ps.setInt(3, f.getClientId());
        ps.setDate(4, f.getDateEmission() == null ? null : Date.valueOf(f.getDateEmission()));
        ps.setDate(5, f.getDateEcheance() == null ? null : Date.valueOf(f.getDateEcheance()));
        ps.setString(6, f.getStatut());
        ps.setBigDecimal(7, f.getMontantHt());
        ps.setBigDecimal(8, f.getMontantTva());
        ps.setBigDecimal(9, f.getMontantTtc());
        ps.setBigDecimal(10, f.getMontantPaye());
    }

    private Facture mapFacture(ResultSet rs) throws SQLException {
        Facture f = new Facture();
        f.setId(rs.getInt("id"));
        f.setNumero(rs.getString("numero"));
        f.setCommandeId((Integer) rs.getObject("commande_id"));
        f.setClientId(rs.getInt("client_id"));
        Date em = rs.getDate("date_emission");
        f.setDateEmission(em == null ? null : em.toLocalDate());
        Date ec = rs.getDate("date_echeance");
        f.setDateEcheance(ec == null ? null : ec.toLocalDate());
        f.setStatut(rs.getString("statut"));
        f.setMontantHt(rs.getBigDecimal("total_ht"));
        f.setMontantTva(rs.getBigDecimal("total_tva"));
        f.setMontantTtc(rs.getBigDecimal("total_ttc"));
        f.setMontantPaye(rs.getBigDecimal("montant_paye"));
        f.setType(rs.getString("type"));
        f.setFactureOrigineId((Integer) rs.getObject("facture_origine_id"));
        f.setMontantAvoir(rs.getBigDecimal("montant_avoir"));
        return f;
    }
}