package com.pme.repository;

import com.pme.domain.Devis;
import com.pme.orm.GenericRepository;

import javax.sql.DataSource;

public class DevisRepository extends GenericRepository<Devis, Integer> {
    public DevisRepository(DataSource dataSource) {
        super(Devis.class, dataSource);
    }
}