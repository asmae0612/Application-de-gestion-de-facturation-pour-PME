package com.pme.repository;

import com.pme.domain.Commande;
import com.pme.domain.CommandeLigne;
import com.pme.exception.AppException;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class CommandeRepository {

    private final DataSource ds;

    public CommandeRepository(DataSource ds) {
        this.ds = ds;
    }

    public List<Commande> findAll() {
        String sql = "SELECT * FROM commande ORDER BY id DESC";
        try (Connection conn = ds.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<Commande> list = new ArrayList<>();
            while (rs.next()) list.add(mapCommande(rs));
            return list;
        } catch (SQLException e) {
            throw new AppException(500, "Erreur SQL commandes");
        }
    }

    public Optional<Commande> findById(int id) {
        try (Connection conn = ds.getConnection()) {
            return findById(conn, id);
        } catch (SQLException e) {
            throw new AppException(500, "Erreur SQL commande " + id);
        }
    }

    public Optional<Commande> findById(Connection conn, int id) throws SQLException {
        String sql = "SELECT * FROM commande WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return Optional.empty();
                Commande c = mapCommande(rs);
                c.setLignes(findLignesByCommande(conn, id));
                return Optional.of(c);
            }
        }
    }

    public Optional<Commande> findByDevis(Connection conn, int devisId) throws SQLException {
        String sql = "SELECT * FROM commande WHERE devis_id = ? LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, devisId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapCommande(rs)) : Optional.empty();
            }
        }
    }

    public boolean existsClient(Connection conn, int clientId) throws SQLException {
        String sql = "SELECT 1 FROM client WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, clientId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public Commande save(Connection conn, Commande c) throws SQLException {
        if (c.getId() == null) {
            String sql = """
                    INSERT INTO commande (numero, client_id, devis_id, date_commande, etat,
                        adresse_livraison_id, adresse_facturation_id, conditions_livraison, conditions_paiement,
                        total_ht, total_tva, total_ttc, created_at, updated_at)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) RETURNING id
                    """;
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                bindCommande(ps, c);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) c.setId(rs.getInt("id"));
                }
            }
        } else {
            String sql = """
                    UPDATE commande SET numero=?, client_id=?, devis_id=?, date_commande=?, etat=?,
                        adresse_livraison_id=?, adresse_facturation_id=?, conditions_livraison=?, conditions_paiement=?,
                        total_ht=?, total_tva=?, total_ttc=?, created_at=?, updated_at=?
                    WHERE id=?
                    """;
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                bindCommande(ps, c);
                ps.setInt(15, c.getId());
                ps.executeUpdate();
            }
        }
        return c;
    }

    public List<CommandeLigne> findLignesByCommande(Connection conn, int commandeId) throws SQLException {
        String sql = "SELECT * FROM commande_ligne WHERE commande_id = ? ORDER BY id";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, commandeId);
            try (ResultSet rs = ps.executeQuery()) {
                List<CommandeLigne> list = new ArrayList<>();
                while (rs.next()) {
                    CommandeLigne l = new CommandeLigne();
                    l.setId(rs.getInt("id"));
                    l.setCommandeId(rs.getInt("commande_id"));
                    l.setProduitId((Integer) rs.getObject("produit_id"));
                    l.setServiceId((Integer) rs.getObject("service_id"));
                    l.setDesignation(rs.getString("designation"));
                    l.setQuantiteCommandee(rs.getInt("quantite_commandee"));
                    l.setQuantiteLivree(rs.getInt("quantite_livree"));
                    l.setPrixUnitaire(rs.getBigDecimal("prix_unitaire"));
                    l.setRemise(rs.getBigDecimal("remise"));
                    l.setTauxTva(rs.getBigDecimal("taux_tva"));
                    l.setTotalHt(rs.getBigDecimal("total_ht"));
                    l.setEtat(rs.getString("etat"));
                    list.add(l);
                }
                return list;
            }
        }
    }

    public void saveLigne(Connection conn, CommandeLigne l) throws SQLException {
        if (l.getId() == null) {
            String sql = """
                    INSERT INTO commande_ligne (commande_id, produit_id, service_id, designation,
                        quantite_commandee, quantite_livree, prix_unitaire, remise, taux_tva, total_ht, etat)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) RETURNING id
                    """;
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                bindLigne(ps, l);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) l.setId(rs.getInt("id"));
                }
            }
        } else {
            String sql = """
                    UPDATE commande_ligne SET commande_id=?, produit_id=?, service_id=?, designation=?,
                        quantite_commandee=?, quantite_livree=?, prix_unitaire=?, remise=?, taux_tva=?, total_ht=?, etat=?
                    WHERE id=?
                    """;
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                bindLigne(ps, l);
                ps.setInt(12, l.getId());
                ps.executeUpdate();
            }
        }
    }

    private void bindCommande(PreparedStatement ps, Commande c) throws SQLException {
        ps.setString(1, c.getNumero());
        ps.setInt(2, c.getClientId());
        ps.setObject(3, c.getDevisId(), Types.INTEGER);
        ps.setDate(4, c.getDateCommande() == null ? null : Date.valueOf(c.getDateCommande()));
        ps.setString(5, c.getEtat());
        ps.setObject(6, c.getAdresseLivraisonId(), Types.INTEGER);
        ps.setObject(7, c.getAdresseFacturationId(), Types.INTEGER);
        ps.setString(8, c.getConditionsLivraison());
        ps.setString(9, c.getConditionsPaiement());
        ps.setBigDecimal(10, c.getTotalHt());
        ps.setBigDecimal(11, c.getTotalTva());
        ps.setBigDecimal(12, c.getTotalTtc());
        ps.setTimestamp(13, c.getCreatedAt() == null ? null : Timestamp.valueOf(c.getCreatedAt()));
        ps.setTimestamp(14, c.getUpdatedAt() == null ? null : Timestamp.valueOf(c.getUpdatedAt()));
    }

    private void bindLigne(PreparedStatement ps, CommandeLigne l) throws SQLException {
        ps.setInt(1, l.getCommandeId());
        ps.setObject(2, l.getProduitId(), Types.INTEGER);
        ps.setObject(3, l.getServiceId(), Types.INTEGER);
        ps.setString(4, l.getDesignation());
        ps.setInt(5, l.getQuantiteCommandee());
        ps.setInt(6, l.getQuantiteLivree());
        ps.setBigDecimal(7, l.getPrixUnitaire());
        ps.setBigDecimal(8, l.getRemise());
        ps.setBigDecimal(9, l.getTauxTva());
        ps.setBigDecimal(10, l.getTotalHt());
        ps.setString(11, l.getEtat());
    }

    private Commande mapCommande(ResultSet rs) throws SQLException {
        Commande c = new Commande();
        c.setId(rs.getInt("id"));
        c.setNumero(rs.getString("numero"));
        c.setClientId(rs.getInt("client_id"));
        c.setDevisId((Integer) rs.getObject("devis_id"));
        Date d = rs.getDate("date_commande");
        c.setDateCommande(d == null ? null : d.toLocalDate());
        c.setEtat(rs.getString("etat"));
        c.setAdresseLivraisonId((Integer) rs.getObject("adresse_livraison_id"));
        c.setAdresseFacturationId((Integer) rs.getObject("adresse_facturation_id"));
        c.setConditionsLivraison(rs.getString("conditions_livraison"));
        c.setConditionsPaiement(rs.getString("conditions_paiement"));
        c.setTotalHt(rs.getBigDecimal("total_ht"));
        c.setTotalTva(rs.getBigDecimal("total_tva"));
        c.setTotalTtc(rs.getBigDecimal("total_ttc"));
        Timestamp cr = rs.getTimestamp("created_at");
        c.setCreatedAt(cr == null ? null : cr.toLocalDateTime());
        Timestamp up = rs.getTimestamp("updated_at");
        c.setUpdatedAt(up == null ? null : up.toLocalDateTime());
        return c;
    }
}