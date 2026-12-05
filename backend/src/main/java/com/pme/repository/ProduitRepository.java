package com.pme.repository;

import com.pme.domain.Produit;
import com.pme.orm.GenericRepository;

import javax.sql.DataSource;

public class ProduitRepository extends GenericRepository<Produit, Integer> {
    public ProduitRepository(DataSource dataSource) {
        super(Produit.class, dataSource);
    }
}