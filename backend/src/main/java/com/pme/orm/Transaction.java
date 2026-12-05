package com.pme.orm;

import com.pme.exception.RepositoryException;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.function.Function;

public class Transaction {

    // Interface : le code à exécuter dans la transaction
    public interface Work<R> {
        R apply(Connection c);
    }

    // Tout réussit (commit) ou tout est annulé (rollback)
    public static <R> R run(DataSource ds, Work<R> work) {
        try (Connection c = ds.getConnection()) {
            c.setAutoCommit(false);
            try {
                R result = work.apply(c);
                c.commit();
                return result;
            } catch (RuntimeException e) {
                c.rollback();
                throw e;
            } finally {
                c.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new RepositoryException("Erreur de transaction", e);
        }
    }
}