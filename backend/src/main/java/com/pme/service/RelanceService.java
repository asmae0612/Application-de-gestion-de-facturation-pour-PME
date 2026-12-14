package com.pme.service;

import com.pme.domain.Facture;
import com.pme.domain.Relance;
import com.pme.exception.AppException;
import com.pme.repository.EmailClientRepository;
import com.pme.repository.FactureRepository;
import com.pme.repository.RelanceRepository;
import jakarta.mail.MessagingException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Relances aux clients pour les factures impayées.
 *
 * Deux façons de relancer :
 *  - automatique : le RetardScheduler appelle relancerAutomatiquement() tous les jours ;
 *  - manuel : le gestionnaire financier appelle relancer(factureId) depuis l'API.
 */
public class RelanceService {

    public static final int NIVEAU_MAX = 3;
    private static final Set<String> CREANCES = Set.of("VALIDEE", "PARTIELLEMENT_PAYEE", "EN_RETARD");

    private final FactureRepository factureRepo;
    private final RelanceRepository relanceRepo;
    private final EmailClientRepository emailRepo;
    private final MailService mailService;
    private final AuditService audit;

    public RelanceService(FactureRepository factureRepo, RelanceRepository relanceRepo,
                          EmailClientRepository emailRepo, MailService mailService,
                          AuditService audit) {
        this.factureRepo = factureRepo;
        this.relanceRepo = relanceRepo;
        this.emailRepo = emailRepo;
        this.mailService = mailService;
        this.audit = audit;
    }

    // ---------- Règle des niveaux de relance ----------

    // 1 à 14 jours de retard : niveau 1 ; 15 à 29 jours : niveau 2 ; 30 jours et plus : niveau 3
    public static int niveauPourRetard(long joursDeRetard) {
        if (joursDeRetard <= 0) return 0;
        if (joursDeRetard < 15) return 1;
        if (joursDeRetard < 30) return 2;
        return NIVEAU_MAX;
    }

    // ---------- Lecture ----------

    public List<Relance> findAll() {
        return relanceRepo.findAll().stream()
                .sorted(Comparator.comparing(Relance::getId).reversed())
                .toList();
    }

    // ---------- Relances automatiques (appelées chaque jour par le RetardScheduler) ----------

    // Envoie la relance du niveau correspondant au retard, une seule fois par niveau et par facture
    public int relancerAutomatiquement() {
        LocalDate aujourdhui = LocalDate.now();
        Map<Integer, Integer> dejaEnvoye = niveauxEnvoyes();
        int envoyees = 0;

        for (Facture f : factureRepo.findCreances()) {
            if (f.getDateEcheance() == null || f.getResteAPayer().signum() <= 0) continue;
            long jours = ChronoUnit.DAYS.between(f.getDateEcheance(), aujourdhui);
            int niveau = niveauPourRetard(jours);
            if (niveau == 0 || niveau <= dejaEnvoye.getOrDefault(f.getId(), 0)) continue;

            String email = emailRepo.findEmail(f.getClientId());
            if (email == null || email.isBlank()) {
                audit.log(null, "RELANCE_IMPOSSIBLE", "FACTURE", f.getId(),
                        "Aucune adresse e-mail pour le client de la facture " + f.getNumero());
                continue;
            }
            String nom = emailRepo.findNom(f.getClientId());

            // Envoi en arrière-plan (CompletableFuture) : le cycle n'attend pas le serveur de mails
            final int niv = niveau;
            mailService.envoyerAsync(email, sujet(f, niveau), corps(nom, f, niveau, jours), null, null)
                    .whenComplete((v, erreur) -> {
                        if (erreur == null) {
                            enregistrer(f, niv, "ENVOYEE", "Relance automatique à " + email);
                            audit.log(null, "RELANCE_AUTO", "FACTURE", f.getId(),
                                    "Relance niveau " + niv + " : " + f.getNumero() + " -> " + email);
                        } else {
                            enregistrer(f, niv, "ECHEC", abreger(erreur.getMessage()));
                        }
                    });
            envoyees++;
        }
        return envoyees;
    }

    // ---------- Relance manuelle (gestionnaire financier) ----------

    public Relance relancer(int factureId, Integer userId) {
        Facture f = factureRepo.findById(factureId)
                .orElseThrow(() -> new AppException(404, "Facture introuvable : " + factureId));
        if (!CREANCES.contains(f.getStatut()))
            throw new AppException(400, "Seule une facture validée et non soldée peut être relancée (statut "
                    + f.getStatut() + ")");
        if (f.getResteAPayer().signum() <= 0)
            throw new AppException(400, "Cette facture est déjà entièrement payée");

        String email = emailRepo.findEmail(f.getClientId());
        if (email == null || email.isBlank())
            throw new AppException(400, "Aucune adresse e-mail pour ce client (ni pour ses contacts)");
        String nom = emailRepo.findNom(f.getClientId());

        int niveau = Math.min(NIVEAU_MAX, niveauxEnvoyes().getOrDefault(f.getId(), 0) + 1);
        long jours = f.getDateEcheance() == null ? 0
                : ChronoUnit.DAYS.between(f.getDateEcheance(), LocalDate.now());

        try {
            mailService.envoyer(email, sujet(f, niveau), corps(nom, f, niveau, jours), null, null);
        } catch (MessagingException e) {
            throw new AppException(502, "Envoi impossible : le serveur d'e-mails (MailHog) est-il démarré ? "
                    + e.getMessage());
        }

        Relance r = enregistrer(f, niveau, "ENVOYEE", "Relance manuelle à " + email);
        audit.log(userId, "RELANCER", "FACTURE", f.getId(),
                "Relance niveau " + niveau + " : " + f.getNumero() + " -> " + email);
        return r;
    }

    // ---------- Méthodes privées ----------

    // facture -> plus haut niveau déjà envoyé avec succès
    private Map<Integer, Integer> niveauxEnvoyes() {
        return relanceRepo.findAll().stream()
                .filter(r -> "ENVOYEE".equals(r.getStatut()))
                .collect(Collectors.toMap(Relance::getFactureId, Relance::getNiveau, Math::max));
    }

    private Relance enregistrer(Facture f, int niveau, String statut, String commentaire) {
        Relance r = new Relance();
        r.setFactureId(f.getId());
        r.setNiveau(niveau);
        r.setDateRelance(LocalDate.now());
        r.setCanal("EMAIL");
        r.setStatut(statut);
        r.setCommentaire(commentaire);
        r.setCreatedAt(LocalDateTime.now());
        return relanceRepo.save(r);
    }

    private String sujet(Facture f, int niveau) {
        return switch (niveau) {
            case 1 -> "Rappel : facture " + f.getNumero() + " arrivée à échéance";
            case 2 -> "2e relance : facture " + f.getNumero() + " impayée";
            default -> "Dernière relance : facture " + f.getNumero() + " impayée";
        };
    }

    private String corps(String nomClient, Facture f, int niveau, long jours) {
        String retard = jours > 0 ? " (échéance dépassée de " + jours + " jour(s))" : "";
        String ton = switch (niveau) {
            case 1 -> "Sauf erreur de notre part, nous n'avons pas encore reçu le règlement de cette facture.";
            case 2 -> "Malgré notre précédent rappel, cette facture reste impayée.";
            default -> "Malgré nos relances, cette facture reste impayée. Merci de régulariser sans délai.";
        };
        return "Bonjour " + nomClient + ",\n\n"
                + ton + "\n\n"
                + "Facture : " + f.getNumero() + "\n"
                + "Échéance : " + f.getDateEcheance() + retard + "\n"
                + "Reste à payer : " + f.getResteAPayer() + " DH\n\n"
                + "Si vous avez déjà payé, merci d'ignorer ce message.\n\n"
                + "Cordialement,\nService facturation";
    }

    private String abreger(String message) {
        if (message == null) return "Erreur d'envoi";
        return message.length() > 200 ? message.substring(0, 200) : message;
    }
}

