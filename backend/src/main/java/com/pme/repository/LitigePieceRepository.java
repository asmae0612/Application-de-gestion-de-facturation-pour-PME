package com.pme.repository;

import com.pme.domain.LitigePiece;
import com.pme.orm.GenericRepository;

import javax.sql.DataSource;
import java.util.Comparator;
import java.util.List;

public class LitigePieceRepository extends GenericRepository<LitigePiece, Integer> {

    public LitigePieceRepository(DataSource dataSource) {
        super(LitigePiece.class, dataSource);
    }

    public List<LitigePiece> findByLitige(int litigeId) {
        return findAll().stream()
                .filter(p -> p.getLitigeId() != null && p.getLitigeId() == litigeId)
                .sorted(Comparator.comparing(LitigePiece::getId))
                .toList();
    }
}