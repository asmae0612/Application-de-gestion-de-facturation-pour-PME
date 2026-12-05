package com.pme.repository;

import com.pme.domain.MouvementStock;
import com.pme.orm.GenericRepository;

import javax.sql.DataSource;

public class MouvementStockRepository extends GenericRepository<MouvementStock, Integer> {
    public MouvementStockRepository(DataSource dataSource) {
        super(MouvementStock.class, dataSource);
    }
}