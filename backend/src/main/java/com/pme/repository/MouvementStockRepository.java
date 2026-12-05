package com.pme.repository;

import com.pme.domain.MouvementStock;
import com.pme.orm.GenericRepository;

import javax.sql.DataSource;
import java.util.Comparator;
import java.util.List;

public class MouvementStockRepository extends GenericRepository<MouvementStock, Integer> {

    public MouvementStockRepository(DataSource dataSource) {
        super(MouvementStock.class, dataSource);
    }

    // Historique d'un produit, le plus récent d'abord (Streams)
    public List<MouvementStock> findByProduit(int produitId) {
        return findAll().stream()
                .filter(m -> m.getProduitId() == produitId)
                .sorted(Comparator.comparing(MouvementStock::getDateMouvement).reversed())
                .toList();
    }
}