package com.pme.repository;

import com.pme.domain.BonLivraisonLigne;
import com.pme.orm.GenericRepository;

import javax.sql.DataSource;
import java.util.List;

public class BonLivraisonLigneRepository extends GenericRepository<BonLivraisonLigne, Integer> {

    public BonLivraisonLigneRepository(DataSource dataSource) {
        super(BonLivraisonLigne.class, dataSource);
    }

    public List<BonLivraisonLigne> findByBon(int bonId) {
        return findAll().stream()
                .filter(l -> l.getBonLivraisonId() == bonId)
                .toList();
    }
}