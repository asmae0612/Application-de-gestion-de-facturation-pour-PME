package com.pme.repository;

import com.pme.domain.BonLivraisonLigne;
import com.pme.orm.GenericRepository;

import javax.sql.DataSource;

public class BonLivraisonLigneRepository extends GenericRepository<BonLivraisonLigne, Integer> {
    public BonLivraisonLigneRepository(DataSource dataSource) {
        super(BonLivraisonLigne.class, dataSource);
    }
}