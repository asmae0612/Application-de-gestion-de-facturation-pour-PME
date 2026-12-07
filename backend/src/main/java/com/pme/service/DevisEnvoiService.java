package com.pme.service;

import com.pme.domain.Devis;
import com.pme.exception.AppException;
import com.pme.repository.EmailClientRepository;
import jakarta.mail.MessagingException;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

public class DevisEnvoiService {

    private final DevisService devisService;
    private final DevisPdfService pdfService;
    private final MailService mailService;
    private final EmailClientRepository emailRepo;
    private final AuditService auditService;

    public DevisEnvoiService(DevisService devisService, DevisPdfService pdfService, MailService mailService,
                             EmailClientRepository emailRepo, AuditService auditService) {
        this.devisService = devisService;
        this.pdfService = pdfService;
        this.mailService = mailService;
        this.emailRepo = emailRepo;
        this.auditService = auditService;
    }

    // PDF du devis (aperçu / téléchargement)
    public byte[] pdf(int id) {
        Devis d = devisService.findById(id);
        return pdfService.generer(d, emailRepo.findNom(d.getClientId()));
    }

    // Génère le PDF, l'envoie au client par e-mail, puis passe le devis à ENVOYE
    public Map<String, Object> envoyer(int id, Integer userId) {
        Devis d = devisService.findById(id);

        if (!"EN_PREPARATION".equals(d.getEtat()) && !"ENVOYE".equals(d.getEtat()))
            throw new AppException(400, "Un devis " + d.getEtat() + " ne peut pas être envoyé");
        if (d.getLignes() == null || d.getLignes().isEmpty())
            throw new AppException(400, "Le devis n'a aucune ligne");
        if (d.getDateValidite() != null && d.getDateValidite().isBefore(LocalDate.now()))
            throw new AppException(400, "Le devis a dépassé sa date de validité");

        String email = emailRepo.findEmail(d.getClientId());
        if (email == null || email.isBlank())
            throw new AppException(400, "Aucune adresse e-mail pour ce client (ni pour ses contacts)");

        String nomClient = emailRepo.findNom(d.getClientId());
        byte[] pdf = pdfService.generer(d, nomClient);

        String corps = "Bonjour " + nomClient + ",\n\n"
                + "Veuillez trouver ci-joint notre devis " + d.getNumero()
                + " d'un montant de " + d.getTotalTtc() + " DH TTC, valable jusqu'au " + d.getDateValidite() + ".\n\n"
                + "Merci de nous confirmer votre accord pour que nous puissions préparer votre commande.\n\n"
                + "Cordialement,\nService commercial";

        try {
            mailService.envoyer(email, "Devis " + d.getNumero(), corps, pdf, d.getNumero() + ".pdf");
        } catch (MessagingException e) {
            throw new AppException(502, "Envoi impossible : le serveur d'e-mails (MailHog) est-il démarré ? " + e.getMessage());
        }

        // Le devis passe à ENVOYE seulement si l'e-mail est bien parti
        String etat = d.getEtat();
        if ("EN_PREPARATION".equals(etat)) {
            etat = devisService.changeEtat(id, "ENVOYE", userId).getEtat();
        }

        if (auditService != null) {
            auditService.log(userId, "ENVOYER", "DEVIS", id, "Devis " + d.getNumero() + " envoye a " + email);
        }

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("message", "Devis envoyé");
        res.put("destinataire", email);
        res.put("etat", etat);
        return res;
    }
}