package com.pme.repository;

import com.pme.domain.Relance;
import com.pme.orm.GenericRepository;

import javax.sql.DataSource;

public class RelanceRepository extends GenericRepository<Relance, Integer> {
    public RelanceRepository(DataSource dataSource) {
        super(Relance.class, dataSource);
    }
}