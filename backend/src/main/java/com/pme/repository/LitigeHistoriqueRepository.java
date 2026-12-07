package com.pme.repository;

import com.pme.domain.LitigeHistorique;
import com.pme.orm.GenericRepository;

import javax.sql.DataSource;
import java.util.Comparator;
import java.util.List;

public class LitigeHistoriqueRepository extends GenericRepository<LitigeHistorique, Integer> {

    public LitigeHistoriqueRepository(DataSource dataSource) {
        super(LitigeHistorique.class, dataSource);
    }

    public List<LitigeHistorique> findByLitige(int litigeId) {
        return findAll().stream()
                .filter(h -> h.getLitigeId() != null && h.getLitigeId() == litigeId)
                .sorted(Comparator.comparing(LitigeHistorique::getId))
                .toList();
    }
}