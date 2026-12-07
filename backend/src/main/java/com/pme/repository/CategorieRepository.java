package com.pme.repository;

import com.pme.domain.BonLivraison;
import com.pme.domain.Categorie;
import com.pme.orm.GenericRepository;

import javax.sql.DataSource;
import java.util.List;

public class CategorieRepository extends GenericRepository<Categorie, Integer> {
    public CategorieRepository(DataSource dataSource) {
        super(Categorie.class,dataSource);
    }

    public List<Categorie> findByType(String type) {
        return findAll().stream()
                .filter(c -> type != null && type.equalsIgnoreCase(c.getType()))
                .toList();
    }

    public List<Categorie> findActives() {
        return findAll().stream()
                .filter(c -> Boolean.TRUE.equals(c.getActif()))
                .toList();
    }
}