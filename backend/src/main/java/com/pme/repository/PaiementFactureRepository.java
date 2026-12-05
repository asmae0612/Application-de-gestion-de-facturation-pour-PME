package com.pme.repository;

import com.pme.domain.PaiementFacture;
import com.pme.orm.GenericRepository;

import javax.sql.DataSource;

public class PaiementFactureRepository extends GenericRepository<PaiementFacture, Integer> {
    public PaiementFactureRepository(DataSource dataSource) {
        super(PaiementFacture.class, dataSource);
    }
}