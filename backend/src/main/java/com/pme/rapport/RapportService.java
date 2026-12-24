package com.pme.rapport;

import com.pme.exception.AppException;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

// Choisit la bonne stratégie : un nouveau rapport = une nouvelle classe dans la liste
public class RapportService {

    private final DataSource ds;
    private final Map<String, RapportStrategy> rapports;

    public RapportService(DataSource ds, List<RapportStrategy> strategies) {
        this.ds = ds;
        this.rapports = strategies.stream()
                .collect(Collectors.toMap(RapportStrategy::code, Function.identity()));
    }

    public Object generer(String code) {
        RapportStrategy rapport = rapports.get(code);
        if (rapport == null) throw new AppException(404, "Rapport inconnu : " + code);
        try (Connection conn = ds.getConnection()) {
            return rapport.generer(conn);
        } catch (SQLException e) {
            throw new AppException(500, "Erreur SQL rapport " + code);
        }
    }
}
