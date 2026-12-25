package com.pme.repository;

import com.pme.domain.LitigePiece;
import com.pme.exception.RepositoryException;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class LitigePieceRepository {

    private final DataSource ds;

    public LitigePieceRepository(DataSource ds) {
        this.ds = ds;
    }

    public List<LitigePiece> findByLitige(int litigeId) {
        String sql = """
                SELECT id, litige_id, nom_fichier, chemin, date_ajout
                FROM litige_piece
                WHERE litige_id = ?
                ORDER BY id
                """;
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, litigeId);
            try (ResultSet rs = ps.executeQuery()) {
                List<LitigePiece> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(map(rs));
                }
                return list;
            }
        } catch (SQLException e) {
            throw new RepositoryException("SQL findByLitige litige_piece", e);
        }
    }

    public Optional<LitigePiece> findById(int id) {
        String sql = """
                SELECT id, litige_id, nom_fichier, chemin, date_ajout
                FROM litige_piece
                WHERE id = ?
                """;
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new RepositoryException("SQL findById litige_piece", e);
        }
    }

    public LitigePiece save(Connection c, LitigePiece p) throws SQLException {
        String sql = """
                INSERT INTO litige_piece (litige_id, nom_fichier, chemin, date_ajout)
                VALUES (?, ?, ?, ?)
                RETURNING id
                """;
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setObject(1, p.getLitigeId(), Types.INTEGER);
            ps.setString(2, p.getNomFichier());
            ps.setString(3, p.getChemin());
            ps.setTimestamp(4, p.getDateAjout() == null ? null : Timestamp.valueOf(p.getDateAjout()));
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    p.setId(rs.getInt("id"));
                }
            }
            return p;
        }
    }

    public boolean deleteById(int id) {
        String sql = "DELETE FROM litige_piece WHERE id = ?";
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RepositoryException("SQL deleteById litige_piece", e);
        }
    }

    private LitigePiece map(ResultSet rs) throws SQLException {
        LitigePiece p = new LitigePiece();
        p.setId(rs.getInt("id"));
        p.setLitigeId((Integer) rs.getObject("litige_id"));
        p.setNomFichier(rs.getString("nom_fichier"));
        p.setChemin(rs.getString("chemin"));
        Timestamp ts = rs.getTimestamp("date_ajout");
        p.setDateAjout(ts == null ? null : ts.toLocalDateTime());
        return p;
    }
}