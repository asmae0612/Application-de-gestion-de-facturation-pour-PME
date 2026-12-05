package com.pme.repository;

import com.pme.domain.AdresseClient;
import com.pme.orm.GenericRepository;

import javax.sql.DataSource;

public class AdresseClientRepository extends GenericRepository<AdresseClient, Integer> {
    public AdresseClientRepository(DataSource dataSource) {
        super(AdresseClient.class, dataSource);
    }
}