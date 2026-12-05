package com.pme.repository;

import com.pme.domain.BonLivraison;
import com.pme.orm.GenericRepository;

import javax.sql.DataSource;

public class BonLivraisonRepository extends GenericRepository<BonLivraison, Integer> {
    public BonLivraisonRepository(DataSource dataSource) {
        super(BonLivraison.class, dataSource);
    }
}