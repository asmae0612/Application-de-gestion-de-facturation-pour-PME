package com.pme.repository;

import com.pme.domain.FactureLigne;
import com.pme.orm.GenericRepository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.Comparator;
import java.util.List;

public class FactureLigneRepository extends GenericRepository<FactureLigne, Integer> {

    public FactureLigneRepository(DataSource dataSource) {
        super(FactureLigne.class, dataSource);
    }

    public List<FactureLigne> findByFacture(int factureId) {
        return findAll().stream()
                .filter(l -> l.getFactureId() != null && l.getFactureId() == factureId)
                .sorted(Comparator.comparing(FactureLigne::getId))
                .toList();
    }

    // Supprime une ligne dans la transaction en cours
    public void supprimer(Connection conn, int id) {
        try (PreparedStatement ps = conn.prepareStatement("DELETE FROM facture_ligne WHERE id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(e.getMessage(), e);
        }
    }
}