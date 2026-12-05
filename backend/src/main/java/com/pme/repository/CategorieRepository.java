package com.pme.repository;

import com.pme.domain.Categorie;
import com.pme.orm.GenericRepository;

import javax.sql.DataSource;

public class CategorieRepository extends GenericRepository<Categorie, Integer> {
    public CategorieRepository(DataSource dataSource) {
        super(Categorie.class, dataSource);
    }
}