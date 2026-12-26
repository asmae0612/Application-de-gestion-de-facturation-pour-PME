package com.pme.service;

import com.pme.domain.Facture;
import com.pme.exception.AppException;
import com.pme.repository.EmailClientRepository;
import jakarta.mail.MessagingException;

import java.util.LinkedHashMap;
import java.util.Map;

public class FactureEnvoiService {

    private final FactureService factureService;
    private final FacturePdfService pdfService;
    private final MailService mailService;
    private final EmailClientRepository emailRepo;
    private final AuditService auditService;

    public FactureEnvoiService(FactureService factureService, FacturePdfService pdfService, MailService mailService,
                               EmailClientRepository emailRepo, AuditService auditService) {
        this.factureService = factureService;
        this.pdfService = pdfService;
        this.mailService = mailService;
        this.emailRepo = emailRepo;
        this.auditService = auditService;
    }

    // PDF de la facture (aperçu / téléchargement)
    public byte[] pdf(int id) {
        Facture f = factureService.findById(id);
        return pdfService.generer(f, emailRepo.findNom(f.getClientId()));
    }

    // Génère le PDF et l'envoie au client par e-mail
    public Map<String, Object> envoyer(int id, Integer userId) {
        Facture f = factureService.findById(id);

        if ("BROUILLON".equals(f.getStatut()))
            throw new AppException(409, "Valide la facture avant de l'envoyer au client");
        if ("ANNULEE".equals(f.getStatut()))
            throw new AppException(400, "Une facture annulée ne peut pas être envoyée");
        if (f.getLignes() == null || f.getLignes().isEmpty())
            throw new AppException(400, "La facture n'a aucune ligne");

        String email = emailRepo.findEmail(f.getClientId());
        if (email == null || email.isBlank())
            throw new AppException(400, "Aucune adresse e-mail pour ce client (ni pour ses contacts)");

        String nomClient = emailRepo.findNom(f.getClientId());
        byte[] pdf = pdfService.generer(f, nomClient);

        boolean avoir = "AVOIR".equals(f.getType());
        String type = avoir ? "Avoir" : "Facture";
        String corps;

        if (avoir) {
            boolean credit = f.getLignes() != null && f.getLignes().stream()
                    .anyMatch(l -> l.getDesignation().startsWith("Avoir - crédit"));
            corps = "Bonjour " + nomClient + ",\n\n"
                    + "Veuillez trouver ci-joint votre avoir " + f.getNumero() + ".\n\n"
                    + "Montant en votre faveur : " + f.getMontantTtc() + " DH TTC\n"
                    + (credit ? "Ce montant a été ajouté à votre crédit client. "
                    + "Il sera déduit de vos prochaines factures.\n" : "")
                    + "\nCordialement,\nService facturation";
        } else {
            String reglement = f.getResteAPayer().signum() > 0
                    ? "Reste à payer : " + f.getResteAPayer() + " DH, avant le " + f.getDateEcheance() + "."
                    : "Cette facture est entièrement réglée.";
            String detail = factureService.messageCredit(f);

            corps = "Bonjour " + nomClient + ",\n\n"
                    + "Veuillez trouver ci-joint votre facture " + f.getNumero() + ".\n\n"
                    + "Montant TTC : " + f.getMontantTtc() + " DH\n"
                    + reglement + "\n"
                    + (detail.isEmpty() ? "" : "\nVotre crédit client :\n" + detail)
                    + "\nMerci pour votre confiance.\n\n"
                    + "Cordialement,\nService facturation";
        }

        try {
            mailService.envoyer(email, type + " " + f.getNumero(), corps, pdf, f.getNumero() + ".pdf");
        } catch (MessagingException e) {
            throw new AppException(502, "Envoi impossible : le serveur d'e-mails (MailHog) est-il démarré ? " + e.getMessage());
        }

        if (auditService != null) {
            auditService.log(userId, "ENVOYER", "FACTURE", id, type + " " + f.getNumero() + " envoyee a " + email);
        }

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("message", avoir ? "Avoir envoyé" : "Facture envoyée");
        res.put("destinataire", email);
        res.put("statut", f.getStatut());
        return res;
    }
}