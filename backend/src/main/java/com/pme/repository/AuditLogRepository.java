package com.pme.repository;

import com.pme.domain.AuditLog;
import com.pme.exception.RepositoryException;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

public class AuditLogRepository {

    private final DataSource ds;

    public AuditLogRepository(DataSource ds) {
        this.ds = ds;
    }

    public AuditLog save(AuditLog log) {
        String sql = """
                INSERT INTO audit_log (utilisateur_id, action, entite, entite_id, details, adresse_ip, created_at)
                VALUES (?, ?, ?, ?, CAST(? AS jsonb), ?, ?)                RETURNING id
                """;
        LocalDateTime created = log.getCreatedAt() != null
                ? log.getCreatedAt()
                : LocalDateTime.now(ZoneOffset.UTC);

        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            bindLog(ps, log, created);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    log.setId(rs.getInt("id"));
                }
            }
            log.setCreatedAt(created);
            return log;
        } catch (SQLException e) {
            // Si utilisateur_id viole une FK (ex: token d'un autre environnement), retente avec NULL
            if (log.getUtilisateurId() != null && "23503".equals(e.getSQLState())) {
                try (Connection c = ds.getConnection();
                     PreparedStatement ps = c.prepareStatement(sql)) {
                    AuditLog fallback = copyWithNullUser(log);
                    bindLog(ps, fallback, created);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            log.setId(rs.getInt("id"));
                        }
                    }
                    log.setUtilisateurId(null);
                    log.setCreatedAt(created);
                    return log;
                } catch (SQLException retryEx) {
                    throw new RepositoryException("Erreur ecriture audit_log (retry)", retryEx);
                }
            }
            throw new RepositoryException("Erreur ecriture audit_log", e);
        }
    }

    public List<AuditLog> findAll() {
        return findFiltered(null, null, null, null);
    }

    public List<AuditLog> findFiltered(Integer utilisateurId, String entite, LocalDateTime du, LocalDateTime au) {
        StringBuilder sql = new StringBuilder("""
                SELECT id, utilisateur_id, action, entite, entite_id, details, adresse_ip, created_at
                FROM audit_log
                WHERE 1=1
                """);
        List<Object> params = new ArrayList<>();

        if (utilisateurId != null) {
            sql.append(" AND utilisateur_id = ?");
            params.add(utilisateurId);
        }
        if (entite != null && !entite.isBlank()) {
            sql.append(" AND UPPER(TRIM(entite)) = UPPER(TRIM(?))");
            params.add(entite);
        }
        if (du != null) {
            sql.append(" AND created_at >= ?");
            params.add(Timestamp.valueOf(du));
        }
        if (au != null) {
            sql.append(" AND created_at <= ?");
            params.add(Timestamp.valueOf(au));
        }
        sql.append(" ORDER BY id DESC, created_at DESC LIMIT 500");

        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                List<AuditLog> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
                return list;
            }
        } catch (SQLException e) {
            throw new RepositoryException("Erreur lecture audit_log", e);
        }
    }

    private void bindLog(PreparedStatement ps, AuditLog log, LocalDateTime created) throws SQLException {
        if (log.getUtilisateurId() != null) {
            ps.setInt(1, log.getUtilisateurId());
        } else {
            ps.setNull(1, Types.INTEGER);
        }
        ps.setString(2, log.getAction());
        ps.setString(3, log.getEntite());
        ps.setString(4, log.getEntiteId());
        ps.setString(5, log.getDetails());
        ps.setString(6, log.getAdresseIp());
        ps.setTimestamp(7, Timestamp.valueOf(created));
    }

    private AuditLog copyWithNullUser(AuditLog src) {
        AuditLog copy = new AuditLog();
        copy.setUtilisateurId(null);
        copy.setAction(src.getAction());
        copy.setEntite(src.getEntite());
        copy.setEntiteId(src.getEntiteId());
        copy.setDetails(src.getDetails());
        copy.setAdresseIp(src.getAdresseIp());
        copy.setCreatedAt(src.getCreatedAt());
        return copy;
    }

    private AuditLog mapRow(ResultSet rs) throws SQLException {
        AuditLog log = new AuditLog();
        log.setId(rs.getInt("id"));
        int uid = rs.getInt("utilisateur_id");
        log.setUtilisateurId(rs.wasNull() ? null : uid);
        log.setAction(rs.getString("action"));
        log.setEntite(rs.getString("entite"));
        log.setEntiteId(rs.getString("entite_id"));
        log.setDetails(rs.getString("details"));
        log.setAdresseIp(rs.getString("adresse_ip"));
        Timestamp ts = rs.getTimestamp("created_at");
        if (ts != null) {
            log.setCreatedAt(ts.toLocalDateTime());
        }
        return log;
    }
}