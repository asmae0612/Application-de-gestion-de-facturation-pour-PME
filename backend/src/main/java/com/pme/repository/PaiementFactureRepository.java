package com.pme.repository;

import com.pme.domain.PaiementFacture;
import com.pme.orm.GenericRepository;

import javax.sql.DataSource;
import java.util.List;

public class PaiementFactureRepository extends GenericRepository<PaiementFacture, Integer> {

    public PaiementFactureRepository(DataSource dataSource) {
        super(PaiementFacture.class, dataSource);
    }

    public List<PaiementFacture> findByFacture(int factureId) {
        return findAll().stream()
                .filter(pf -> pf.getFactureId() == factureId)
                .toList();
    }
}