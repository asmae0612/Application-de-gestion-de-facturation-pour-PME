package com.pme.repository;

import com.pme.domain.Paiement;
import com.pme.orm.GenericRepository;

import javax.sql.DataSource;

public class PaiementRepository extends GenericRepository<Paiement, Integer> {
    public PaiementRepository(DataSource dataSource) {
        super(Paiement.class, dataSource);
    }
}