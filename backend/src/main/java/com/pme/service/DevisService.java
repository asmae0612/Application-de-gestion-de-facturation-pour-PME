package com.pme.service;

import com.pme.domain.Devis;
import com.pme.domain.DevisLigne;
import com.pme.domain.Produit;
import com.pme.exception.AppException;
import com.pme.repository.ClientRepository;
import com.pme.repository.DevisLigneRepository;
import com.pme.repository.DevisRepository;
import com.pme.repository.DevisVersionRepository;
import com.pme.repository.ProduitRepository;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class DevisService {

    private static final Set<String> ETATS =
            Set.of("EN_PREPARATION", "ENVOYE", "ACCEPTE", "REFUSE", "EXPIRE");

    private final DevisRepository devisRepo;
    private final ClientRepository clientRepo;
    private final DataSource ds;
    private final AuditService auditService;
    private final DevisLigneRepository ligneRepo;
    private final ProduitRepository produitRepo;
    private final DevisVersionService versionService;

    public DevisService(DevisRepository devisRepo, ClientRepository clientRepo,
                        DataSource ds, AuditService auditService) {
        this(devisRepo, clientRepo, ds, auditService,
                new DevisVersionService(new DevisVersionRepository(ds), devisRepo, ds, auditService));
    }

    public DevisService(DevisRepository devisRepo, ClientRepository clientRepo,
                        DataSource ds, AuditService auditService,
                        DevisVersionService versionService) {
        this.devisRepo = devisRepo;
        this.clientRepo = clientRepo;
        this.ds = ds;
        this.auditService = auditService;
        this.ligneRepo = new DevisLigneRepository(ds);
        this.produitRepo = new ProduitRepository(ds);
        this.versionService = versionService;
    }

    public List<Devis> findAll() {
        return devisRepo.findAll();
    }

    public Devis findById(int id) {
        Devis d = devisRepo.findById(id)
                .orElseThrow(() -> new AppException(404, "Devis introuvable : " + id));
        d.setLignes(ligneRepo.findByDevis(id));
        return d;
    }

    public List<Devis> findByClient(int clientId) {
        return devisRepo.findByClient(clientId);
    }

    public Devis create(Devis d, Integer userId) {
        if (d == null || d.getClientId() == null) {
            throw new AppException(400, "clientId obligatoire");
        }
        clientRepo.findById(d.getClientId())
                .orElseThrow(() -> new AppException(404, "Client introuvable : " + d.getClientId()));

        List<DevisLigne> lignes = d.getLignes();
        LocalDateTime now = LocalDateTime.now();
        d.setId(null);
        d.setNumero("T" + System.nanoTime());
        if (d.getDateEtablissement() == null) d.setDateEtablissement(LocalDate.now());
        if (d.getDateValidite() == null) d.setDateValidite(d.getDateEtablissement().plusDays(30));
        verifierDates(d);
        d.setEtat("EN_PREPARATION");
        d.setVersionCourante(1);
        d.setTotalHt(BigDecimal.ZERO);
        d.setTotalTva(BigDecimal.ZERO);
        d.setTotalTtc(BigDecimal.ZERO);
        d.setCreatedAt(now);
        d.setUpdatedAt(now);

        Devis created;
        try (Connection conn = ds.getConnection()) {
            conn.setAutoCommit(false);
            try {
                devisRepo.save(conn, d);
                d.setNumero(String.format("DEV-%03d", d.getId()));
                if (lignes != null && !lignes.isEmpty()) {
                    appliquerLignes(conn, d, lignes);
                }
                created = devisRepo.save(conn, d);
                if (versionService != null) {
                    versionService.enregistrerSnapshot(conn, created, "Création initiale", userId);
                }
                conn.commit();
            } catch (RuntimeException | SQLException e) {
                conn.rollback();
                if (e instanceof AppException ae) throw ae;
                e.printStackTrace();
                throw new AppException(500, "Erreur SQL creation devis : " + e.getMessage());
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new AppException(500, "Erreur connexion SQL");
        }

        if (auditService != null) {
            auditService.log(userId, "CREATE", "DEVIS", created.getId(),
                    "Creation devis " + created.getNumero() + " pour client " + created.getClientId());
        }
        return created;
    }

    public Devis update(int id, Devis data, Integer userId) {
        if (data == null) {
            throw new AppException(400, "Données de mise à jour obligatoires");
        }
        Devis updated;
        try (Connection conn = ds.getConnection()) {
            conn.setAutoCommit(false);
            try {
                Devis d = devisRepo.findById(conn, id)
                        .orElseThrow(() -> new AppException(404, "Devis introuvable : " + id));
                if ("ACCEPTE".equals(d.getEtat())) {
                    throw new AppException(400, "Un devis accepté ne peut plus être modifié");
                }
                if (data.getClientId() != null) {
                    clientRepo.findById(data.getClientId())
                            .orElseThrow(() -> new AppException(404, "Client introuvable : " + data.getClientId()));
                    d.setClientId(data.getClientId());
                }
                if (data.getDateValidite() != null) d.setDateValidite(data.getDateValidite());
                if (data.getNotes() != null) d.setNotes(data.getNotes());
                verifierDates(d);

                int nextVersion = (d.getVersionCourante() == null ? 1 : d.getVersionCourante()) + 1;
                d.setVersionCourante(nextVersion);
                d.setUpdatedAt(LocalDateTime.now());
                List<DevisLigne> lignes = data.getLignes();
                if (lignes != null && !lignes.isEmpty()) {
                    appliquerLignes(conn, d, lignes);
                } else {
                    d.setLignes(ligneRepo.findByDevis(d.getId()));
                }
                updated = devisRepo.save(conn, d);
                if (versionService != null) {
                    versionService.enregistrerSnapshot(conn, updated, "Mise à jour v" + nextVersion, userId);
                }
                conn.commit();
            } catch (RuntimeException | SQLException e) {
                conn.rollback();
                if (e instanceof AppException ae) throw ae;
                throw new AppException(500, "Erreur SQL mise a jour devis");
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new AppException(500, "Erreur connexion SQL");
        }

        if (auditService != null) {
            auditService.log(userId, "UPDATE", "DEVIS", updated.getId(),
                    "Mise a jour devis " + updated.getNumero() + " (v" + updated.getVersionCourante() + ")");
        }
        return updated;
    }

    public Devis changeEtat(int id, String nouvelEtat, Integer userId) {
        if (nouvelEtat == null || !ETATS.contains(nouvelEtat)) {
            throw new AppException(400, "Etat invalide : EN_PREPARATION, ENVOYE, ACCEPTE, REFUSE ou EXPIRE");
        }
        Devis saved;
        try (Connection conn = ds.getConnection()) {
            conn.setAutoCommit(false);
            try {
                Devis d = devisRepo.findById(conn, id)
                        .orElseThrow(() -> new AppException(404, "Devis introuvable : " + id));
                if ("ACCEPTE".equals(d.getEtat())) {
                    throw new AppException(400, "Un devis accepté ne peut plus changer d'état");
                }
                d.setLignes(ligneRepo.findByDevis(id));
                d.setEtat(nouvelEtat);
                d.setUpdatedAt(LocalDateTime.now());
                saved = devisRepo.save(conn, d);
                saved.setLignes(d.getLignes());
                conn.commit();
            } catch (RuntimeException | SQLException e) {
                conn.rollback();
                if (e instanceof AppException ae) throw ae;
                throw new AppException(500, "Erreur SQL changement etat devis" + e.getMessage());
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new AppException(500, "Erreur connexion SQL");
        }

        if (auditService != null) {
            auditService.log(userId, "CHANGE_ETAT", "DEVIS", saved.getId(),
                    "Nouvel etat " + saved.getEtat() + " pour devis " + saved.getNumero());
        }
        return saved;
    }

    private void verifierDates(Devis d) {
        if (d.getDateValidite().isBefore(d.getDateEtablissement())) {
            throw new AppException(400, "La date de validite ne peut pas etre avant la date d'etablissement");
        }
    }

    private void appliquerLignes(Connection conn, Devis d, List<DevisLigne> lignes) throws SQLException {
        ligneRepo.deleteByDevis(conn, d.getId());

        BigDecimal cent = new BigDecimal("100");
        BigDecimal ht = BigDecimal.ZERO;
        BigDecimal tva = BigDecimal.ZERO;
        List<DevisLigne> enregistrees = new ArrayList<>();

        for (DevisLigne l : lignes) {
            completer(conn, l);

            BigDecimal brut = l.getPrixUnitaire().multiply(BigDecimal.valueOf(l.getQuantite()));
            BigDecimal ligneHt = brut.multiply(cent.subtract(l.getRemise()))
                    .divide(cent, 2, RoundingMode.HALF_UP);

            l.setId(null);
            l.setDevisId(d.getId());
            l.setTotalHt(ligneHt);
            ligneRepo.save(conn, l);

            ht = ht.add(ligneHt);
            tva = tva.add(ligneHt.multiply(l.getTauxTva()).divide(cent, 2, RoundingMode.HALF_UP));
            enregistrees.add(l);
        }
        d.setTotalHt(ht);
        d.setTotalTva(tva);
        d.setTotalTtc(ht.add(tva));
        d.setLignes(enregistrees);
    }

    private void completer(Connection conn, DevisLigne l) throws SQLException {
        if ((l.getProduitId() == null) == (l.getServiceId() == null)) {
            throw new AppException(400, "Une ligne doit avoir un produitId OU un serviceId");
        }
        if (l.getQuantite() == null || l.getQuantite() <= 0) {
            throw new AppException(400, "La quantité doit être positive");
        }
        if (l.getProduitId() != null) {
            Produit p = produitRepo.findById(conn, l.getProduitId())
                    .orElseThrow(() -> new AppException(404, "Produit introuvable : " + l.getProduitId()));
            if (l.getDesignation() == null || l.getDesignation().isBlank()) l.setDesignation(p.getNom());
            if (l.getPrixUnitaire() == null) l.setPrixUnitaire(p.getPrixVente());
            if (l.getTauxTva() == null) l.setTauxTva(p.getTauxTva());
        } else {
            String sql = "SELECT designation, tarif, taux_tva, actif FROM service WHERE id = ?";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, l.getServiceId());
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        throw new AppException(404, "Service introuvable : " + l.getServiceId());
                    }
                    if (!rs.getBoolean("actif")) {
                        throw new AppException(400, "Service désactivé : " + l.getServiceId());
                    }
                    if (l.getDesignation() == null || l.getDesignation().isBlank()) {
                        l.setDesignation(rs.getString("designation"));
                    }
                    if (l.getPrixUnitaire() == null) {
                        l.setPrixUnitaire(rs.getBigDecimal("tarif"));
                    }
                    BigDecimal tva = rs.getBigDecimal("taux_tva");
                    if (l.getTauxTva() == null) {
                        l.setTauxTva(tva != null ? tva : new BigDecimal("20"));
                    }
                }
            }
        }
        if (l.getDesignation() == null || l.getDesignation().isBlank()) {
            throw new AppException(400, "designation obligatoire");
        }
        if (l.getPrixUnitaire() == null) throw new AppException(400, "prixUnitaire obligatoire");
        if (l.getTauxTva() == null) throw new AppException(400, "tauxTva obligatoire");

        if (l.getRemise() == null) l.setRemise(BigDecimal.ZERO);
        BigDecimal remiseGros = new BigDecimal("10");
        if (l.getQuantite() > 20 && l.getRemise().compareTo(remiseGros) < 0) {
            l.setRemise(remiseGros);
        }
    }
}