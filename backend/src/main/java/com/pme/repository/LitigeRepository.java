package com.pme.repository;

import com.pme.domain.Litige;
import com.pme.orm.GenericRepository;

import javax.sql.DataSource;

public class LitigeRepository extends GenericRepository<Litige, Integer> {
    public LitigeRepository(DataSource dataSource) {
        super(Litige.class, dataSource);
    }
}