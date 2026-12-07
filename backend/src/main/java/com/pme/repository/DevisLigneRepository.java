package com.pme.repository;

import com.pme.domain.DevisLigne;
import com.pme.exception.RepositoryException;
import com.pme.orm.GenericRepository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.List;

public class DevisLigneRepository extends GenericRepository<DevisLigne, Integer> {

    public DevisLigneRepository(DataSource dataSource) {
        super(DevisLigne.class, dataSource);
    }

    public List<DevisLigne> findByDevis(int devisId) {
        return findAll().stream()
                .filter(l -> l.getDevisId() == devisId)
                .toList();
    }

    // Supprime les anciennes lignes (dans la transaction en cours)
    public void deleteByDevis(Connection conn, int devisId) {
        try (PreparedStatement ps = conn.prepareStatement("DELETE FROM devis_ligne WHERE devis_id = ?")) {
            ps.setInt(1, devisId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RepositoryException("Erreur de suppression des lignes", e);
        }
    }
}