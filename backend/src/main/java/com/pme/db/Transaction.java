package com.pme.db;

import com.pme.exception.RepositoryException;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;

public final class Transaction {

    private Transaction() {
    }

    public interface Work<R> {
        R apply(Connection c) throws SQLException;
    }

    public interface VoidWork {
        void apply(Connection c) throws SQLException;
    }

    public static <R> R run(DataSource ds, Work<R> work) {
        try (Connection c = ds.getConnection()) {
            boolean previousAutoCommit = c.getAutoCommit();
            c.setAutoCommit(false);
            try {
                R result = work.apply(c);
                c.commit();
                return result;
            } catch (RuntimeException e) {
                rollbackQuietly(c);
                throw e;
            } catch (SQLException e) {
                rollbackQuietly(c);
                throw new RepositoryException("Erreur SQL dans la transaction", e);
            } finally {
                restoreAutoCommitQuietly(c, previousAutoCommit);
            }
        } catch (SQLException e) {
            throw new RepositoryException("Erreur de connexion / transaction", e);
        }
    }

    public static void runVoid(DataSource ds, VoidWork work) {
        run(ds, c -> {
            work.apply(c);
            return null;
        });
    }

    private static void rollbackQuietly(Connection c) {
        try {
            c.rollback();
        } catch (SQLException ignored) {
        }
    }

    private static void restoreAutoCommitQuietly(Connection c, boolean previousAutoCommit) {
        try {
            c.setAutoCommit(previousAutoCommit);
        } catch (SQLException ignored) {
        }
    }
}