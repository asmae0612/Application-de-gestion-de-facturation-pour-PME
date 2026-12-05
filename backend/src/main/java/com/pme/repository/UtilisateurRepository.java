package com.pme.repository;

import com.pme.domain.Utilisateur;
import com.pme.orm.GenericRepository;

import javax.sql.DataSource;
import java.util.Optional;

public class UtilisateurRepository extends GenericRepository<Utilisateur, Integer> {

    public UtilisateurRepository(DataSource dataSource) {
        super(Utilisateur.class, dataSource);
    }

    public Optional<Utilisateur> findByLogin(String login) {
        return findAll().stream()
                .filter(u -> login.equalsIgnoreCase(u.getUsername()) || login.equalsIgnoreCase(u.getEmail()))
                .findFirst();
    }
}