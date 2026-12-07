package com.pme.repository;

import com.pme.domain.Commande;
import com.pme.orm.GenericRepository;

import javax.sql.DataSource;
import java.util.Optional;

public class CommandeRepository extends GenericRepository<Commande, Integer> {

    public CommandeRepository(DataSource dataSource) {
        super(Commande.class, dataSource);
    }

    // Une commande existe-t-elle déjà pour ce devis ?
    public Optional<Commande> findByDevis(int devisId) {
        return findAll().stream()
                .filter(c -> c.getDevisId() != null && c.getDevisId() == devisId)
                .findFirst();
    }
}