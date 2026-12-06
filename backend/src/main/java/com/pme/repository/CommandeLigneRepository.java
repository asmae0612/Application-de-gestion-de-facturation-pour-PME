package com.pme.repository;

import com.pme.domain.CommandeLigne;
import com.pme.orm.GenericRepository;

import javax.sql.DataSource;
import java.util.List;

public class CommandeLigneRepository extends GenericRepository<CommandeLigne, Integer> {

    public CommandeLigneRepository(DataSource dataSource) {
        super(CommandeLigne.class, dataSource);
    }

    public List<CommandeLigne> findByCommande(int commandeId) {
        return findAll().stream()
                .filter(l -> l.getCommandeId() == commandeId)
                .toList();
    }
}