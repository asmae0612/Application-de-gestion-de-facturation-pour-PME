package com.pme.repository;

import com.pme.domain.DevisLigne;
import com.pme.orm.GenericRepository;

import javax.sql.DataSource;

public class DevisLigneRepository extends GenericRepository<DevisLigne, Integer> {
    public DevisLigneRepository(DataSource dataSource) {
        super(DevisLigne.class, dataSource);
    }
}