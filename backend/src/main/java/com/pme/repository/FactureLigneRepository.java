package com.pme.repository;

import com.pme.domain.FactureLigne;
import com.pme.orm.GenericRepository;

import javax.sql.DataSource;

public class FactureLigneRepository extends GenericRepository<FactureLigne, Integer> {
    public FactureLigneRepository(DataSource dataSource) {
        super(FactureLigne.class, dataSource);
    }
}