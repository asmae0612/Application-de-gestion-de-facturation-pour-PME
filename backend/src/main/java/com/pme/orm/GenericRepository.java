package com.pme.orm;

import com.pme.exception.RepositoryException;

import javax.sql.DataSource;
import java.lang.reflect.Field;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

public class GenericRepository<T, ID> {

    private final Class<T> type;
    private final DataSource dataSource;
    private final String table;
    private final Field idField;
    private final List<Field> columnFields = new ArrayList<>(); // sans l'id
    private final List<Field> allFields = new ArrayList<>();    // avec l'id

    public GenericRepository(Class<T> type, DataSource dataSource) {
        this.type = type;
        this.dataSource = dataSource;

        Table t = type.getAnnotation(Table.class);
        if (t == null) {
            throw new IllegalArgumentException(type.getSimpleName() + " n'a pas l'annotation @Table");
        }
        this.table = t.name();

        Field foundId = null;
        for (Field f : type.getDeclaredFields()) {
            if (!f.isAnnotationPresent(Column.class)) continue;
            f.setAccessible(true);
            allFields.add(f);
            if (f.isAnnotationPresent(Id.class)) {
                foundId = f;
            } else {
                columnFields.add(f);
            }
        }
        if (foundId == null) {
            throw new IllegalArgumentException(type.getSimpleName() + " n'a pas de champ @Id");
        }
        this.idField = foundId;
    }

    // ---------- Opérations publiques ----------

    public T save(T entity) {
        return get(idField, entity) == null ? insert(entity) : update(entity);
    }

    public Optional<T> findById(ID id) {
        String sql = "SELECT * FROM " + table + " WHERE " + col(idField) + " = ?";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setObject(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new RepositoryException("Erreur de lecture dans " + table, e);
        }
    }

    public List<T> findAll() {
        String sql = "SELECT * FROM " + table + " ORDER BY " + col(idField);
        List<T> result = new ArrayList<>();
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                result.add(map(rs));
            }
            return result;
        } catch (SQLException e) {
            throw new RepositoryException("Erreur de lecture dans " + table, e);
        }
    }

    public boolean deleteById(ID id) {
        String sql = "DELETE FROM " + table + " WHERE " + col(idField) + " = ?";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setObject(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RepositoryException("Erreur de suppression dans " + table, e);
        }
    }

    // ---------- Méthodes internes ----------

    private T insert(T entity) {
        String cols = columnFields.stream().map(this::col).collect(Collectors.joining(", "));
        String marks = columnFields.stream().map(f -> "?").collect(Collectors.joining(", "));
        String sql = "INSERT INTO " + table + " (" + cols + ") VALUES (" + marks + ") RETURNING " + col(idField);

        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < columnFields.size(); i++) {
                ps.setObject(i + 1, get(columnFields.get(i), entity));
            }
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                set(idField, entity, rs.getObject(1, idField.getType()));
            }
            return entity;
        } catch (SQLException e) {
            throw new RepositoryException("Erreur d'insertion dans " + table, e);
        }
    }

    private T update(T entity) {
        String sets = columnFields.stream().map(f -> col(f) + " = ?").collect(Collectors.joining(", "));
        String sql = "UPDATE " + table + " SET " + sets + " WHERE " + col(idField) + " = ?";

        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < columnFields.size(); i++) {
                ps.setObject(i + 1, get(columnFields.get(i), entity));
            }
            ps.setObject(columnFields.size() + 1, get(idField, entity));
            ps.executeUpdate();
            return entity;
        } catch (SQLException e) {
            throw new RepositoryException("Erreur de mise a jour dans " + table, e);
        }
    }

    private T map(ResultSet rs) {
        try {
            T obj = type.getDeclaredConstructor().newInstance();
            for (Field f : allFields) {
                set(f, obj, rs.getObject(col(f), f.getType()));
            }
            return obj;
        } catch (ReflectiveOperationException | SQLException e) {
            throw new RepositoryException("Erreur de conversion ligne -> objet (" + type.getSimpleName() + ")", e);
        }
    }

    private String col(Field f) {
        return f.getAnnotation(Column.class).name();
    }

    private Object get(Field f, T entity) {
        try {
            return f.get(entity);
        } catch (IllegalAccessException e) {
            throw new RepositoryException("Lecture impossible du champ " + f.getName(), e);
        }
    }

    private void set(Field f, T entity, Object value) {
        try {
            f.set(entity, value);
        } catch (IllegalAccessException e) {
            throw new RepositoryException("Ecriture impossible du champ " + f.getName(), e);
        }
    }
}