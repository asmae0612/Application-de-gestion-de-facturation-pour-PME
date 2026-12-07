package com.pme.repository;

import com.pme.domain.Prestation;
import com.pme.orm.GenericRepository;

import javax.sql.DataSource;

public class PrestationRepository extends GenericRepository<Prestation, Integer> {

    public PrestationRepository(DataSource dataSource) {
        super(Prestation.class, dataSource);
    }
}