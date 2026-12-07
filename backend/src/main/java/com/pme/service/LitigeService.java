package com.pme.service;

import com.pme.domain.Facture;
import com.pme.domain.Litige;
import com.pme.domain.LitigeHistorique;
import com.pme.domain.LitigePiece;
import com.pme.exception.AppException;
import com.pme.orm.Transaction;
import com.pme.repository.FactureRepository;
import com.pme.repository.LitigeHistoriqueRepository;
import com.pme.repository.LitigePieceRepository;
import com.pme.repository.LitigeRepository;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.sql.Connection;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class LitigeService {

    // Transitions autorisées : statut actuel -> statuts suivants possibles
    private static final Map<String, Set<String>> TRANSITIONS = Map.of(
            "OUVERT", Set.of("EN_COURS_ANALYSE", "CLOS"),
            "EN_COURS_ANALYSE", Set.of("RESOLU", "CLOS"),
            "RESOLU", Set.of("CLOS"),
            "CLOS", Set.of()
    );

    // Décisions possibles : le client paie, le client est bloqué pour ses prochaines commandes, voie légale
    private static final Set<String> DECISIONS =
            Set.of("PAIEMENT_EXIGE", "CLIENT_BLOQUE", "VOIE_LEGALE", "AUCUNE");

    private final LitigeRepository litigeRepo;
    private final LitigePieceRepository pieceRepo;
    private final LitigeHistoriqueRepository historiqueRepo;
    private final FactureRepository factureRepo;
    private final DataSource ds;
    private final AuditService auditService;

    public LitigeService(LitigeRepository litigeRepo, LitigePieceRepository pieceRepo,
                         LitigeHistoriqueRepository historiqueRepo, FactureRepository factureRepo,
                         DataSource ds, AuditService auditService) {
        this.litigeRepo = litigeRepo;
        this.pieceRepo = pieceRepo;
        this.historiqueRepo = historiqueRepo;
        this.factureRepo = factureRepo;
        this.ds = ds;
        this.auditService = auditService;
    }

    // ---------- Lecture ----------

    public List<Litige> findAll(String statut, Integer clientId) {
        List<Litige> res = (statut != null && !statut.isBlank()) ? litigeRepo.findByStatut(statut) : litigeRepo.findAll();
        return res.stream()
                .filter(l -> clientId == null || clientId.equals(l.getClientId()))
                .sorted(Comparator.comparing(Litige::getId).reversed())
                .toList();
    }

    public Litige findById(int id) {
        Litige l = litigeRepo.findById(id)
                .orElseThrow(() -> new AppException(404, "Litige introuvable : " + id));
        l.setPieces(pieceRepo.findByLitige(id));
        l.setHistorique(historiqueRepo.findByLitige(id));
        return l;
    }

    public LitigePiece findPiece(int litigeId, int pieceId) {
        return pieceRepo.findById(pieceId)
                .filter(p -> p.getLitigeId() != null && p.getLitigeId() == litigeId)
                .orElseThrow(() -> new AppException(404, "Pièce introuvable : " + pieceId));
    }

    // Factures en retard depuis 7 jours ou plus, sans litige ouvert : un litige peut être ouvert
    public List<Map<String, Object>> facturesEligibles() {
        LocalDate aujourdhui = LocalDate.now();
        LocalDate limite = aujourdhui.minusDays(7);
        List<Map<String, Object>> res = new ArrayList<>();

        for (Facture f : factureRepo.findCreances()) {
            if (f.getDateEcheance() != null && !f.getDateEcheance().isAfter(limite)
                    && !litigeRepo.existeOuvertPourFacture(f.getId())) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("factureId", f.getId());
                m.put("numero", f.getNumero());
                m.put("clientId", f.getClientId());
                m.put("dateEcheance", f.getDateEcheance());
                m.put("joursDeRetard", ChronoUnit.DAYS.between(f.getDateEcheance(), aujourdhui));
                m.put("resteAPayer", f.getResteAPayer());
                res.add(m);
            }
        }
        return res;
    }

    // ---------- Ouverture ----------

    public Litige ouvrir(Litige data, Integer userId) {
        if (data.getFactureId() == null) throw new AppException(400, "factureId obligatoire");
        if (data.getDescription() == null || data.getDescription().isBlank())
            throw new AppException(400, "La description du problème est obligatoire");

        Facture f = factureRepo.findById(data.getFactureId())
                .orElseThrow(() -> new AppException(404, "Facture introuvable : " + data.getFactureId()));
        if ("BROUILLON".equals(f.getStatut()))
            throw new AppException(400, "Un litige ne peut concerner qu'une facture validée");
        if (litigeRepo.existeOuvertPourFacture(f.getId()))
            throw new AppException(409, "Cette facture a déjà un litige en cours");

        BigDecimal montant = data.getMontantConteste();
        if (montant != null && (montant.signum() <= 0 || montant.compareTo(f.getMontantTtc()) > 0))
            throw new AppException(400, "Le montant contesté doit être positif et ne pas dépasser le total de la facture ("
                    + f.getMontantTtc() + " DH)");

        // Le motif est obligatoire en base : par défaut, on en fabrique un
        String motif = (data.getMotif() != null && !data.getMotif().isBlank())
                ? data.getMotif() : "Contestation de la facture " + f.getNumero();
        if (motif.length() > 255) motif = motif.substring(0, 255);

        LocalDateTime now = LocalDateTime.now();
        Litige l = new Litige();
        l.setNumero("T" + System.nanoTime());
        l.setFactureId(f.getId());
        l.setClientId(f.getClientId());
        l.setMotif(motif);
        l.setDescription(data.getDescription());
        l.setStatut("OUVERT");
        l.setMontantConteste(montant);
        l.setDateOuverture(LocalDate.now());
        l.setOuvertPar(userId);
        l.setCreatedAt(now);
        l.setUpdatedAt(now);

        // litige + première ligne d'historique : tout réussit ou tout est annulé
        Litige created = Transaction.run(ds, conn -> {
            litigeRepo.save(conn, l);
            l.setNumero(String.format("LIT-%03d", l.getId()));
            litigeRepo.save(conn, l);
            historiser(conn, l.getId(), userId, null, "OUVERT", null, "Ouverture : " + l.getDescription());
            return l;
        });

        audit(userId, "CREATE", created.getId(),
                "Ouverture litige " + created.getNumero() + " pour facture " + f.getNumero());
        return findById(created.getId());
    }

    // ---------- Changement de statut ----------

    public Litige changerStatut(int id, String nouveauStatut, String decision, String commentaire, Integer userId) {
        if (nouveauStatut == null || !TRANSITIONS.containsKey(nouveauStatut))
            throw new AppException(400, "Statut invalide : OUVERT, EN_COURS_ANALYSE, RESOLU ou CLOS");
        if (decision != null && !DECISIONS.contains(decision))
            throw new AppException(400, "Décision invalide : PAIEMENT_EXIGE, CLIENT_BLOQUE, VOIE_LEGALE ou AUCUNE");

        Litige saved = Transaction.run(ds, conn -> {
            Litige l = litigeRepo.findById(conn, id)
                    .orElseThrow(() -> new AppException(404, "Litige introuvable : " + id));

            String ancien = l.getStatut();
            if (!TRANSITIONS.getOrDefault(ancien, Set.of()).contains(nouveauStatut))
                throw new AppException(400, "Passage impossible : " + ancien + " -> " + nouveauStatut);
            if ("RESOLU".equals(nouveauStatut) && decision == null && l.getDecision() == null)
                throw new AppException(400, "Une décision est obligatoire pour résoudre le litige");

            l.setStatut(nouveauStatut);
            if (decision != null) l.setDecision(decision);
            if (("RESOLU".equals(nouveauStatut) || "CLOS".equals(nouveauStatut)) && l.getDateResolution() == null)
                l.setDateResolution(LocalDate.now());
            l.setUpdatedAt(LocalDateTime.now());
            litigeRepo.save(conn, l);

            historiser(conn, id, userId, ancien, nouveauStatut, decision, commentaire);
            return l;
        });

        audit(userId, "CHANGE_STATUT", id, saved.getNumero() + " -> " + nouveauStatut
                + (decision != null ? " (" + decision + ")" : ""));
        return findById(id);
    }

    // ---------- Échanges et pièces ----------

    // Un échange (qui a écrit quoi) sans changer le statut
    public Litige commenter(int id, String texte, Integer userId) {
        if (texte == null || texte.isBlank()) throw new AppException(400, "Commentaire vide");
        Litige l = litigeRepo.findById(id)
                .orElseThrow(() -> new AppException(404, "Litige introuvable : " + id));
        if ("CLOS".equals(l.getStatut())) throw new AppException(400, "Ce litige est clos");

        Transaction.run(ds, conn -> {
            historiser(conn, id, userId, l.getStatut(), l.getStatut(), null, texte);
            return null;
        });
        return findById(id);
    }

    public Litige ajouterPiece(int id, String nomFichier, String chemin, Integer userId) {
        Litige l = litigeRepo.findById(id)
                .orElseThrow(() -> new AppException(404, "Litige introuvable : " + id));
        if ("CLOS".equals(l.getStatut())) throw new AppException(400, "Ce litige est clos");

        Transaction.run(ds, conn -> {
            LitigePiece p = new LitigePiece();
            p.setLitigeId(id);
            p.setNomFichier(nomFichier);
            p.setChemin(chemin);
            p.setDateAjout(LocalDateTime.now());
            pieceRepo.save(conn, p);
            historiser(conn, id, userId, l.getStatut(), l.getStatut(), null, "Pièce jointe ajoutée : " + nomFichier);
            return p;
        });
        return findById(id);
    }

    // ---------- Méthodes privées ----------

    private void historiser(Connection conn, int litigeId, Integer auteurId, String ancien, String nouveau,
                            String decision, String commentaire) {
        LitigeHistorique h = new LitigeHistorique();
        h.setLitigeId(litigeId);
        h.setDateAction(LocalDateTime.now());
        h.setAuteurId(auteurId);
        h.setAncienStatut(ancien);
        h.setNouveauStatut(nouveau);
        h.setDecision(decision);
        h.setCommentaire(commentaire);
        historiqueRepo.save(conn, h);
    }

    private void audit(Integer userId, String action, Integer id, String message) {
        if (auditService != null) auditService.log(userId, action, "LITIGE", id, message);
    }
}