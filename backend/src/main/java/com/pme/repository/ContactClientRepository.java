package com.pme.repository;

import com.pme.domain.ContactClient;
import com.pme.orm.GenericRepository;

import javax.sql.DataSource;
import java.util.Comparator;
import java.util.List;

public class ContactClientRepository extends GenericRepository<ContactClient, Integer> {

    public ContactClientRepository(DataSource dataSource) {
        super(ContactClient.class, dataSource);
    }

    public List<ContactClient> findByClientId(int clientId) {
        return findAll().stream()
                .filter(c -> c.getClientId() != null && c.getClientId().equals(clientId))
                .sorted(Comparator
                        .comparing((ContactClient c) -> Boolean.TRUE.equals(c.getPrincipal())).reversed()
                        .thenComparing(ContactClient::getId, Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();
    }
}