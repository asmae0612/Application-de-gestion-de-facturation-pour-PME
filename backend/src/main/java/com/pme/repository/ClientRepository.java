package com.pme.repository;

import com.pme.exception.RepositoryException;

import com.pme.domain.Client;
import com.pme.domain.Commande;
import com.pme.domain.Facture;
import com.pme.domain.Litige;
import com.pme.domain.Paiement;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.math.BigDecimal;

public class ClientRepository {

    private final DataSource ds;

    public ClientRepository(DataSource ds) {
        this.ds = ds;
    }

    public List<Client> findAll() {
        String sql = "SELECT * FROM client ORDER BY id DESC";
        List<Client> list = new ArrayList<>();
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapClient(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new RuntimeException("SQL findAll client", e);
        }
    }

    public Optional<Client> findById(int id) {
        String sql = "SELECT * FROM client WHERE id = ?";
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapClient(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new RuntimeException("SQL findById client", e);
        }
    }

    public Client insert(Connection c, Client cl) throws SQLException {
        String sql = """
            INSERT INTO client (code, type, nom, prenom, email, telephone, adresse, ville, pays, ice,
                                delai_paiement, remise, plafond_encours, actif, created_at, updated_at)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            RETURNING id
            """;
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime createdAt = cl.getCreatedAt() != null ? cl.getCreatedAt() : now;
        LocalDateTime updatedAt = cl.getUpdatedAt() != null ? cl.getUpdatedAt() : createdAt;

        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, cl.getCode());
            ps.setString(2, cl.getType());
            ps.setString(3, cl.getNom());
            ps.setString(4, cl.getPrenom());
            ps.setString(5, cl.getEmail());
            ps.setString(6, cl.getTelephone());
            ps.setString(7, cl.getAdresse());
            ps.setString(8, cl.getVille());
            ps.setString(9, cl.getPays());
            ps.setString(10, cl.getIce());
            ps.setInt(11, cl.getDelaiPaiement() != null ? cl.getDelaiPaiement() : 30);
            ps.setBigDecimal(12, cl.getRemise());
            ps.setBigDecimal(13, cl.getPlafondEncours());
            ps.setBoolean(14, Boolean.TRUE.equals(cl.getActif()));
            ps.setTimestamp(15, Timestamp.valueOf(createdAt));
            ps.setTimestamp(16, Timestamp.valueOf(updatedAt));
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    cl.setId(rs.getInt("id"));
                }
            }
            cl.setCreatedAt(createdAt);
            cl.setUpdatedAt(updatedAt);
            return cl;
        }
    }

    public void updateCode(Connection c, int id, String code) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "UPDATE client SET code = ?, updated_at = NOW() WHERE id = ?")) {
            ps.setString(1, code);
            ps.setInt(2, id);
            ps.executeUpdate();
        }
    }

    public Client update(Client cl) {
        String sql = """
            UPDATE client SET type = ?, nom = ?, prenom = ?, email = ?, telephone = ?,
                  adresse = ?, ville = ?, pays = ?, ice = ?, delai_paiement = ?,
                  remise = ?, plafond_encours = ?, actif = ?, updated_at = NOW()
            WHERE id = ?
            """;
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, cl.getType());
            ps.setString(2, cl.getNom());
            ps.setString(3, cl.getPrenom());
            ps.setString(4, cl.getEmail());
            ps.setString(5, cl.getTelephone());
            ps.setString(6, cl.getAdresse());
            ps.setString(7, cl.getVille());
            ps.setString(8, cl.getPays());
            ps.setString(9, cl.getIce());
            ps.setInt(10, cl.getDelaiPaiement() != null ? cl.getDelaiPaiement() : 30);
            ps.setBigDecimal(11, cl.getRemise());
            ps.setBigDecimal(12, cl.getPlafondEncours());
            ps.setBoolean(13, Boolean.TRUE.equals(cl.getActif()));
            ps.setInt(14, cl.getId());
            ps.executeUpdate();
            return cl;
        } catch (SQLException e) {
            throw new RuntimeException("SQL update client", e);
        }
    }

    public void deactivate(int id) {
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "UPDATE client SET actif = false, updated_at = NOW() WHERE id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("SQL deactivate client", e);
        }
    }

    public List<Commande> findCommandesByClientId(int clientId) {
        String sql = "SELECT id, numero, client_id, etat, total_ttc FROM commande WHERE client_id = ? ORDER BY id DESC";
        List<Commande> list = new ArrayList<>();
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, clientId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Commande cmd = new Commande();
                    cmd.setId(rs.getInt("id"));
                    cmd.setNumero(rs.getString("numero"));
                    cmd.setClientId(rs.getInt("client_id"));
                    cmd.setEtat(rs.getString("etat"));
                    cmd.setTotalTtc(rs.getBigDecimal("total_ttc"));
                    list.add(cmd);
                }
            }
            return list;
        } catch (SQLException e) {
            throw new RuntimeException("SQL commande client", e);
        }
    }

    public List<Facture> findFacturesByClientId(int clientId) {
        String sql = "SELECT id, numero, client_id, commande_id, date_emission, date_echeance, statut, "
                + "total_ht, total_tva, total_ttc, montant_paye, type "
                + "FROM facture WHERE client_id = ? ORDER BY id DESC";
        List<Facture> list = new ArrayList<>();
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, clientId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Facture f = new Facture();
                    f.setId(rs.getInt("id"));
                    f.setNumero(rs.getString("numero"));
                    f.setClientId(rs.getInt("client_id"));
                    f.setCommandeId(rs.getObject("commande_id", Integer.class));

                    Date dEmission = rs.getDate("date_emission");
                    if (dEmission != null) f.setDateEmission(dEmission.toLocalDate());

                    Date dEcheance = rs.getDate("date_echeance");
                    if (dEcheance != null) f.setDateEcheance(dEcheance.toLocalDate());

                    f.setStatut(rs.getString("statut"));
                    f.setType(rs.getString("type"));

                    BigDecimal totalHt = rs.getBigDecimal("total_ht");
                    if (totalHt != null) f.setMontantHt(totalHt);

                    BigDecimal totalTva = rs.getBigDecimal("total_tva");
                    if (totalTva != null) f.setMontantTva(totalTva);

                    BigDecimal totalTtc = rs.getBigDecimal("total_ttc");
                    if (totalTtc != null) f.setMontantTtc(totalTtc);

                    BigDecimal montantPaye = rs.getBigDecimal("montant_paye");
                    if (montantPaye != null) f.setMontantPaye(montantPaye);

                    list.add(f);
                }
            }
            return list;
        } catch (SQLException e) {
            throw new RepositoryException("SQL facture client", e);
        }
    }

    public List<Paiement> findPaiementsByClientId(int clientId) {
        String sql = """
            SELECT DISTINCT p.id, p.reference, p.client_id, p.date_paiement, p.mode_paiement, p.montant
            FROM paiement p
            JOIN paiement_facture pf ON pf.paiement_id = p.id
            JOIN facture f ON f.id = pf.facture_id
            WHERE f.client_id = ?
            ORDER BY p.id DESC
            """;
        List<Paiement> list = new ArrayList<>();
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, clientId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Paiement p = new Paiement();
                    p.setId(rs.getInt("id"));
                    p.setReference(rs.getString("reference"));
                    p.setClientId(rs.getObject("client_id", Integer.class));
                    Date d = rs.getDate("date_paiement");
                    if (d != null) p.setDatePaiement(d.toLocalDate());
                    p.setModePaiement(rs.getString("mode_paiement"));
                    p.setMontant(rs.getBigDecimal("montant"));
                    list.add(p);
                }
            }
            return list;
        } catch (SQLException e) {
            throw new RuntimeException("SQL paiement client", e);
        }
    }

    public List<Litige> findLitigesByClientId(int clientId) {
        String sql = """
            SELECT l.id, l.facture_id, l.motif, l.statut, l.created_at
            FROM litige l
            JOIN facture f ON f.id = l.facture_id
            WHERE f.client_id = ?
            ORDER BY l.id DESC
            """;
        List<Litige> list = new ArrayList<>();
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, clientId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Litige l = new Litige();
                    l.setId(rs.getInt("id"));
                    l.setFactureId(rs.getInt("facture_id"));
                    l.setMotif(rs.getString("motif"));
                    l.setStatut(rs.getString("statut"));
                    Timestamp ts = rs.getTimestamp("created_at");
                    if (ts != null) l.setCreatedAt(ts.toLocalDateTime());
                    list.add(l);
                }
            }
            return list;
        } catch (SQLException e) {
            throw new RuntimeException("SQL litige client", e);
        }
    }

    private Client mapClient(ResultSet rs) throws SQLException {
        Client cl = new Client();
        cl.setId(rs.getInt("id"));
        cl.setCode(rs.getString("code"));
        cl.setType(rs.getString("type"));
        cl.setNom(rs.getString("nom"));
        cl.setPrenom(rs.getString("prenom"));
        cl.setEmail(rs.getString("email"));
        cl.setTelephone(rs.getString("telephone"));
        cl.setAdresse(rs.getString("adresse"));
        cl.setVille(rs.getString("ville"));
        cl.setPays(rs.getString("pays"));
        cl.setIce(rs.getString("ice"));
        cl.setDelaiPaiement(rs.getObject("delai_paiement", Integer.class));
        cl.setRemise(rs.getBigDecimal("remise"));
        cl.setPlafondEncours(rs.getBigDecimal("plafond_encours"));
        cl.setSoldeCredit(rs.getBigDecimal("solde_credit"));
        cl.setActif(rs.getObject("actif", Boolean.class));
        Timestamp tsCreated = rs.getTimestamp("created_at");
        if (tsCreated != null) {
            cl.setCreatedAt(tsCreated.toLocalDateTime());
        }
        Timestamp tsUpdated = rs.getTimestamp("updated_at");
        if (tsUpdated != null) {
            cl.setUpdatedAt(tsUpdated.toLocalDateTime());
        }
        return cl;
    }

    // Ajoute un montant au crédit du client, dans la transaction en cours
    public void ajouterCredit(Connection c, int clientId, BigDecimal montant) throws SQLException {
        String sql = "UPDATE client SET solde_credit = solde_credit + ?, updated_at = NOW() WHERE id = ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setBigDecimal(1, montant);
            ps.setInt(2, clientId);
            ps.executeUpdate();
        }
    }
}