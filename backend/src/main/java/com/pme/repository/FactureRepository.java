package com.pme.repository;

import com.pme.domain.Facture;
import com.pme.orm.GenericRepository;

import javax.sql.DataSource;

public class FactureRepository extends GenericRepository<Facture, Integer> {
    public FactureRepository(DataSource dataSource) {
        super(Facture.class, dataSource);
    }
}