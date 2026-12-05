package com.pme.repository;

import com.pme.domain.ContactClient;
import com.pme.orm.GenericRepository;

import javax.sql.DataSource;

public class ContactClientRepository extends GenericRepository<ContactClient, Integer> {
    public ContactClientRepository(DataSource dataSource) {
        super(ContactClient.class, dataSource);
    }
}