package com.pme.service;

import com.pme.domain.Facture;
import com.pme.domain.Litige;
import com.pme.domain.LitigeHistorique;
import com.pme.domain.LitigePiece;
import com.pme.exception.AppException;
import com.pme.exception.RepositoryException;
import com.pme.repository.FactureRepository;
import com.pme.repository.LitigeHistoriqueRepository;
import com.pme.repository.LitigePieceRepository;
import com.pme.repository.LitigeRepository;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public class LitigeService {

    public static final Set<String> STATUTS_AUTORISES = Set.of(
            "OUVERT",
            "EN_COURS",
            "EN_ATTENTE_CLIENT",
            "RESOLU",
            "CLOS"
    );

    public static final Set<String> DECISIONS_AUTORISEES = Set.of(
            "AVOIR_EMIS",
            "REMISE_ACCORDEE",
            "PAIEMENT_EXIGE",
            "CLIENT_BLOQUE",
            "REJETE",
            "SANS_SUITE"
    );

    private final LitigeRepository litigeRepo;
    private final LitigePieceRepository pieceRepo;
    private final LitigeHistoriqueRepository historiqueRepo;
    private final FactureRepository factureRepo;
    private final DataSource ds;
    private final AuditService audit;

    public LitigeService(LitigeRepository litigeRepo,
                         LitigePieceRepository pieceRepo,
                         LitigeHistoriqueRepository historiqueRepo,
                         FactureRepository factureRepo,
                         DataSource ds,
                         AuditService audit) {
        this.litigeRepo = litigeRepo;
        this.pieceRepo = pieceRepo;
        this.historiqueRepo = historiqueRepo;
        this.factureRepo = factureRepo;
        this.ds = ds;
        this.audit = audit;
    }

    public List<Litige> findAll() {
        return litigeRepo.findAll();
    }

    public Optional<Litige> findById(int id) {
        return litigeRepo.findById(id);
    }

    public List<Litige> findByStatut(String statut) {
        return litigeRepo.findByStatut(statut);
    }

    public List<Litige> findByClient(int clientId) {
        return litigeRepo.findByClient(clientId);
    }

    public List<LitigePiece> findPieces(int litigeId) {
        litigeRepo.findById(litigeId)
                .orElseThrow(() -> new AppException(404, "Litige introuvable : " + litigeId));
        return pieceRepo.findByLitige(litigeId);
    }

    public List<LitigeHistorique> findHistorique(int litigeId) {
        litigeRepo.findById(litigeId)
                .orElseThrow(() -> new AppException(404, "Litige introuvable : " + litigeId));
        return historiqueRepo.findByLitige(litigeId);
    }

    public boolean isClientBloque(int clientId) {
        return litigeRepo.clientBloque(clientId);
    }

    public Litige ouvrir(int factureId,
                         String motif,
                         String description,
                         BigDecimal montantConteste,
                         Integer userId) {
        if (motif == null || motif.isBlank()) {
            throw new AppException(400, "Le motif du litige est obligatoire");
        }

        Litige saved;
        try (Connection conn = ds.getConnection()) {
            conn.setAutoCommit(false);
            try {
                Facture facture = factureRepo.findById(conn, factureId)
                        .orElseThrow(() -> new AppException(404, "Facture introuvable : " + factureId));

                if (litigeRepo.existeOuvertPourFacture(factureId)) {
                    throw new AppException(409, "Un litige est déjà ouvert pour la facture " + factureId);
                }

                LocalDateTime now = LocalDateTime.now();
                Litige litige = new Litige();
                litige.setNumero("T" + System.nanoTime());
                litige.setFactureId(facture.getId());
                litige.setClientId(facture.getClientId());
                litige.setMotif(motif.trim());
                litige.setDescription(description);
                litige.setStatut("OUVERT");
                litige.setMontantConteste(montantConteste != null ? montantConteste : facture.getMontantTtc());
                litige.setDateOuverture(LocalDate.now());
                litige.setOuvertPar(userId);
                litige.setCreatedAt(now);
                litige.setUpdatedAt(now);

                litigeRepo.save(conn, litige);
                litige.setNumero(String.format("LIT-%d-%04d", LocalDate.now().getYear(), litige.getId()));
                litige.setUpdatedAt(LocalDateTime.now());
                litigeRepo.save(conn, litige);

                LitigeHistorique hist = new LitigeHistorique();
                hist.setLitigeId(litige.getId());
                hist.setDateAction(now);
                hist.setAuteurId(userId);
                hist.setAncienStatut(null);
                hist.setNouveauStatut("OUVERT");
                hist.setDecision(null);
                hist.setCommentaire("Ouverture du litige");
                historiqueRepo.save(conn, hist);

                saved = litige;
                conn.commit();
            } catch (RuntimeException | SQLException e) {
                rollbackQuietly(conn);
                if (e instanceof AppException ae) throw ae;
                if (e instanceof RepositoryException re) throw re;
                throw new AppException(500, "Erreur SQL lors de l'ouverture du litige");
            } finally {
                resetAutoCommitQuietly(conn);
            }
        } catch (SQLException e) {
            throw new AppException(500, "Erreur connexion SQL");
        }

        audit.log(userId, "OUVERTURE_LITIGE", "LITIGE", saved.getId(),
                "Litige " + saved.getNumero() + " sur facture " + factureId);
        return saved;
    }
    public List<Facture> facturesEligibles() {
        return factureRepo.findAll().stream()
                .filter(f -> List.of("VALIDEE", "PARTIELLEMENT_PAYEE", "EN_RETARD").contains(f.getStatut()))
                .filter(f -> !litigeRepo.existeOuvertPourFacture(f.getId()))
                .toList();
    }

    public List<Litige> findAll(String statut, Integer clientId) {
        List<Litige> base = (statut != null && !statut.isBlank())
                ? litigeRepo.findByStatut(statut.trim().toUpperCase())
                : litigeRepo.findAll();
        if (clientId == null) {
            return base;
        }
        return base.stream()
                .filter(l -> clientId.equals(l.getClientId()))
                .toList();
    }

    public LitigePiece findPiece(int litigeId, int pieceId) {
        litigeRepo.findById(litigeId)
                .orElseThrow(() -> new AppException(404, "Litige introuvable : " + litigeId));
        return pieceRepo.findById(pieceId)
                .filter(p -> p.getLitigeId() != null && p.getLitigeId() == litigeId)
                .orElseThrow(() -> new AppException(404, "Pièce introuvable : " + pieceId));
    }

    public LitigeHistorique commenter(int litigeId, String commentaire, Integer userId) {
        if (commentaire == null || commentaire.isBlank()) {
            throw new AppException(400, "Le commentaire est obligatoire");
        }
        Litige litige = litigeRepo.findById(litigeId)
                .orElseThrow(() -> new AppException(404, "Litige introuvable : " + litigeId));

        try (Connection conn = ds.getConnection()) {
            conn.setAutoCommit(false);
            try {
                LitigeHistorique hist = new LitigeHistorique();
                hist.setLitigeId(litige.getId());
                hist.setDateAction(LocalDateTime.now());
                hist.setAuteurId(userId);
                hist.setAncienStatut(litige.getStatut());
                hist.setNouveauStatut(litige.getStatut());
                hist.setDecision(litige.getDecision());
                hist.setCommentaire(commentaire.trim());
                LitigeHistorique saved = historiqueRepo.save(conn, hist);
                conn.commit();
                audit.log(userId, "COMMENTAIRE_LITIGE", "LITIGE", litigeId, commentaire.trim());
                return saved;
            } catch (RuntimeException | SQLException e) {
                rollbackQuietly(conn);
                if (e instanceof AppException ae) throw ae;
                if (e instanceof RepositoryException re) throw re;
                throw new AppException(500, "Erreur SQL lors de l'ajout du commentaire");
            } finally {
                resetAutoCommitQuietly(conn);
            }
        } catch (SQLException e) {
            throw new AppException(500, "Erreur connexion SQL");
        }
    }

    public LitigePiece ajouterPiece(int litigeId, String nomFichier, String chemin, Integer userId) {
        if (nomFichier == null || nomFichier.isBlank() || chemin == null || chemin.isBlank()) {
            throw new AppException(400, "Nom de fichier et chemin obligatoires");
        }

        LitigePiece saved;
        try (Connection conn = ds.getConnection()) {
            conn.setAutoCommit(false);
            try {
                litigeRepo.findById(conn, litigeId)
                        .orElseThrow(() -> new AppException(404, "Litige introuvable : " + litigeId));

                LitigePiece piece = new LitigePiece();
                piece.setLitigeId(litigeId);
                piece.setNomFichier(nomFichier.trim());
                piece.setChemin(chemin.trim());
                piece.setDateAjout(LocalDateTime.now());

                saved = pieceRepo.save(conn, piece);
                conn.commit();
            } catch (RuntimeException | SQLException e) {
                rollbackQuietly(conn);
                if (e instanceof AppException ae) throw ae;
                if (e instanceof RepositoryException re) throw re;
                throw new AppException(500, "Erreur SQL lors de l'ajout de pièce");
            } finally {
                resetAutoCommitQuietly(conn);
            }
        } catch (SQLException e) {
            throw new AppException(500, "Erreur connexion SQL");
        }

        audit.log(userId, "AJOUT_PIECE_LITIGE", "LITIGE", litigeId,
                "Pièce #" + saved.getId() + " (" + saved.getNomFichier() + ")");
        return saved;
    }

    public Litige changerStatut(int litigeId,
                                String nouveauStatut,
                                String decision,
                                String commentaire,
                                Integer userId) {
        if (nouveauStatut == null || !STATUTS_AUTORISES.contains(nouveauStatut.toUpperCase())) {
            throw new AppException(400, "Statut de litige invalide : " + nouveauStatut);
        }
        String statutNormalized = nouveauStatut.toUpperCase();

        String decisionNormalized = null;
        if (decision != null && !decision.isBlank()) {
            decisionNormalized = decision.toUpperCase();
            if (!DECISIONS_AUTORISEES.contains(decisionNormalized)) {
                throw new AppException(400, "Décision de litige invalide : " + decision);
            }
        }

        Litige updated;
        try (Connection conn = ds.getConnection()) {
            conn.setAutoCommit(false);
            try {
                Litige litige = litigeRepo.findById(conn, litigeId)
                        .orElseThrow(() -> new AppException(404, "Litige introuvable : " + litigeId));

                String ancienStatut = litige.getStatut();
                if ("CLOS".equals(ancienStatut)) {
                    throw new AppException(409, "Un litige clos ne peut plus être modifié");
                }

                LocalDateTime now = LocalDateTime.now();
                litige.setStatut(statutNormalized);
                if (decisionNormalized != null) {
                    litige.setDecision(decisionNormalized);
                }
                if (("RESOLU".equals(statutNormalized) || "CLOS".equals(statutNormalized))
                        && litige.getDateResolution() == null) {
                    litige.setDateResolution(LocalDate.now());
                }
                litige.setUpdatedAt(now);

                litigeRepo.save(conn, litige);

                LitigeHistorique hist = new LitigeHistorique();
                hist.setLitigeId(litige.getId());
                hist.setDateAction(now);
                hist.setAuteurId(userId);
                hist.setAncienStatut(ancienStatut);
                hist.setNouveauStatut(statutNormalized);
                hist.setDecision(litige.getDecision());
                hist.setCommentaire(commentaire);
                historiqueRepo.save(conn, hist);

                updated = litige;
                conn.commit();
            } catch (RuntimeException | SQLException e) {
                rollbackQuietly(conn);
                if (e instanceof AppException ae) throw ae;
                if (e instanceof RepositoryException re) throw re;
                throw new AppException(500, "Erreur SQL lors du changement de statut");
            } finally {
                resetAutoCommitQuietly(conn);
            }
        } catch (SQLException e) {
            throw new AppException(500, "Erreur connexion SQL");
        }

        audit.log(userId, "STATUT_LITIGE", "LITIGE", updated.getId(),
                "Statut " + updated.getStatut() + " / décision " + updated.getDecision());
        return updated;
    }

    public boolean supprimerPiece(int pieceId, Integer userId) {
        LitigePiece piece = pieceRepo.findById(pieceId)
                .orElseThrow(() -> new AppException(404, "Pièce introuvable : " + pieceId));
        boolean deleted = pieceRepo.deleteById(pieceId);
        if (deleted && piece.getLitigeId() != null) {
            audit.log(userId, "SUPPR_PIECE_LITIGE", "LITIGE", piece.getLitigeId(),
                    "Suppression pièce #" + pieceId);
        }
        return deleted;
    }

    private void rollbackQuietly(Connection conn) {
        try {
            conn.rollback();
        } catch (SQLException ignored) {
        }
    }

    private void resetAutoCommitQuietly(Connection conn) {
        try {
            conn.setAutoCommit(true);
        } catch (SQLException ignored) {
        }
    }
}