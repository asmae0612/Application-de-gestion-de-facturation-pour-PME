package com.pme.repository;

import com.pme.domain.Commande;
import com.pme.orm.GenericRepository;

import javax.sql.DataSource;

public class CommandeRepository extends GenericRepository<Commande, Integer> {
    public CommandeRepository(DataSource dataSource) {
        super(Commande.class, dataSource);
    }
}