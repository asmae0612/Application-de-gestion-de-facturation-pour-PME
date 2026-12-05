package com.pme.repository;

import com.pme.domain.CommandeLigne;
import com.pme.orm.GenericRepository;

import javax.sql.DataSource;

public class CommandeLigneRepository extends GenericRepository<CommandeLigne, Integer> {
    public CommandeLigneRepository(DataSource dataSource) {
        super(CommandeLigne.class, dataSource);
    }
}