package com.pme.repository;

import com.pme.domain.Service;
import com.pme.orm.GenericRepository;

import javax.sql.DataSource;
import java.util.Comparator;
import java.util.List;

public class ServiceRepository extends GenericRepository<Service, Integer> {

    public ServiceRepository(DataSource dataSource) {
        super(Service.class, dataSource);
    }

    public List<Service> findActifs() {
        return findAll().stream()
                .filter(s -> Boolean.TRUE.equals(s.getActif()))
                .sorted(Comparator.comparing(Service::getId, Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
    }

    public List<Service> findByCategorie(int categorieId) {
        return findAll().stream()
                .filter(s -> s.getCategorieId() != null && s.getCategorieId() == categorieId)
                .sorted(Comparator.comparing(Service::getId, Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
    }
}