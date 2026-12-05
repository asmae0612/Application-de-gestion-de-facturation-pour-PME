package com.pme.repository;

import com.pme.domain.Devis;
import com.pme.orm.GenericRepository;

import javax.sql.DataSource;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public class DevisRepository extends GenericRepository<Devis, Integer> {

    public DevisRepository(DataSource dataSource) {
        super(Devis.class, dataSource);
    }

    public List<Devis> findByClient(int clientId) {
        return findAll().stream()
                .filter(d -> d.getClientId() != null && d.getClientId() == clientId)
                .sorted(Comparator.comparing(
                        Devis::getDateEtablissement,
                        Comparator.nullsLast(Comparator.naturalOrder())
                ).reversed())
                .toList();
    }

    public Optional<Devis> findByNumero(String numero) {
        if (numero == null || numero.isBlank()) {
            return Optional.empty();
        }
        return findAll().stream()
                .filter(d -> numero.equalsIgnoreCase(d.getNumero()))
                .findFirst();
    }

    public List<Devis> findByEtat(String etat) {
        if (etat == null || etat.isBlank()) {
            return List.of();
        }
        return findAll().stream()
                .filter(d -> etat.equalsIgnoreCase(d.getEtat()))
                .sorted(Comparator.comparing(
                        Devis::getId,
                        Comparator.nullsLast(Comparator.naturalOrder())
                ).reversed())
                .toList();
    }
}