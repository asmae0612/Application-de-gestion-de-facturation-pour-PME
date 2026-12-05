package com.pme.repository;

import com.pme.domain.Client;
import com.pme.orm.GenericRepository;

import javax.sql.DataSource;

public class ClientRepository extends GenericRepository<Client, Integer> {
    public ClientRepository(DataSource dataSource) {
        super(Client.class, dataSource);
    }
}