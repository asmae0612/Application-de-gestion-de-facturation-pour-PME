package com.pme.repository;

import com.pme.domain.BonLivraison;
import com.pme.orm.GenericRepository;

import javax.sql.DataSource;
import java.util.List;

public class BonLivraisonRepository extends GenericRepository<BonLivraison, Integer> {

    public BonLivraisonRepository(DataSource dataSource) {
        super(BonLivraison.class, dataSource);
    }

    public List<BonLivraison> findByCommande(int commandeId) {
        return findAll().stream()
                .filter(b -> b.getCommandeId() == commandeId)
                .toList();
    }
}