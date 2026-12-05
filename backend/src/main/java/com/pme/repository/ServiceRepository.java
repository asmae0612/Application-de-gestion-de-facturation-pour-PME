package com.pme.repository;

import com.pme.domain.Service;
import com.pme.orm.GenericRepository;

import javax.sql.DataSource;

public class ServiceRepository extends GenericRepository<Service, Integer> {
    public ServiceRepository(DataSource dataSource) {
        super(Service.class, dataSource);
    }
}