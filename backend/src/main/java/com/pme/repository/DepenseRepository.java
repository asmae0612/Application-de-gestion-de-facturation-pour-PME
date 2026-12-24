package com.pme.repository;

import com.pme.domain.Depense;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class DepenseRepository {

    private final DataSource ds;

    public DepenseRepository(DataSource ds) {
        this.ds = ds;
    }

    public List<Depense> findAll() {
        String sql = "SELECT * FROM depense ORDER BY date_depense DESC, id DESC";
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<Depense> list = new ArrayList<>();
            while (rs.next()) {
                list.add(map(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new RuntimeException("SQL findAll depense", e);
        }
    }

    public Optional<Depense> findById(int id) {
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT * FROM depense WHERE id = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new RuntimeException("SQL findById depense", e);
        }
    }

    public boolean fournisseurExiste(int id) {
        return existe("SELECT 1 FROM fournisseur WHERE id = ?", id);
    }

    public boolean factureExiste(int id) {
        return existe("SELECT 1 FROM facture WHERE id = ?", id);
    }

    // L'id est reservé dans la sequence pour construire le numero avant l'insertion
    public Depense insert(Depense d) {
        String sql = """
            INSERT INTO depense (id, numero, fournisseur_id, facture_id, categorie, date_depense,
                                 montant_ht, montant_tva, montant_ttc, statut, description, created_at)
            SELECT n, 'DEP-' || CASE WHEN n < 1000 THEN lpad(n::text, 3, '0') ELSE n::text END,
                   ?, ?, ?, ?, ?, ?, ?, ?, ?, ?
            FROM (SELECT nextval(pg_get_serial_sequence('depense', 'id'))::int AS n) s
            RETURNING id, numero
            """;
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            remplir(ps, d);
            ps.setTimestamp(10, Timestamp.valueOf(d.getCreatedAt()));
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                d.setId(rs.getInt("id"));
                d.setNumero(rs.getString("numero"));
            }
            return d;
        } catch (SQLException e) {
            throw new RuntimeException("SQL insert depense", e);
        }
    }

    public Depense update(Depense d) {
        String sql = """
            UPDATE depense SET fournisseur_id = ?, facture_id = ?, categorie = ?, date_depense = ?,
                   montant_ht = ?, montant_tva = ?, montant_ttc = ?, statut = ?, description = ?,
                   updated_at = CURRENT_TIMESTAMP
            WHERE id = ?
            """;
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            remplir(ps, d);
            ps.setInt(10, d.getId());
            ps.executeUpdate();
            return d;
        } catch (SQLException e) {
            throw new RuntimeException("SQL update depense", e);
        }
    }

    public void annuler(int id) {
        String sql = "UPDATE depense SET statut = 'ANNULEE', updated_at = CURRENT_TIMESTAMP WHERE id = ?";
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("SQL annuler depense", e);
        }
    }

    private boolean existe(String sql, int id) {
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new RuntimeException("SQL verification depense", e);
        }
    }

    private void remplir(PreparedStatement ps, Depense d) throws SQLException {
        ps.setObject(1, d.getFournisseurId(), Types.INTEGER);
        ps.setObject(2, d.getFactureId(), Types.INTEGER);
        ps.setString(3, d.getCategorie());
        ps.setDate(4, Date.valueOf(d.getDateDepense()));
        ps.setBigDecimal(5, d.getMontantHt());
        ps.setBigDecimal(6, d.getMontantTva());
        ps.setBigDecimal(7, d.getMontantTtc());
        ps.setString(8, d.getStatut());
        ps.setString(9, d.getDescription());
    }

    private Depense map(ResultSet rs) throws SQLException {
        Depense d = new Depense();
        d.setId(rs.getInt("id"));
        d.setNumero(rs.getString("numero"));
        d.setFournisseurId(rs.getObject("fournisseur_id", Integer.class));
        d.setFactureId(rs.getObject("facture_id", Integer.class));
        d.setCategorie(rs.getString("categorie"));
        d.setDateDepense(rs.getDate("date_depense").toLocalDate());
        d.setMontantHt(rs.getBigDecimal("montant_ht"));
        d.setMontantTva(rs.getBigDecimal("montant_tva"));
        d.setMontantTtc(rs.getBigDecimal("montant_ttc"));
        d.setStatut(rs.getString("statut"));
        d.setDescription(rs.getString("description"));
        d.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
        return d;
    }
}
