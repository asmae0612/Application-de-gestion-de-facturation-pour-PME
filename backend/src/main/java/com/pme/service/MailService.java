package com.pme.service;

import jakarta.activation.DataHandler;
import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.Multipart;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeBodyPart;
import jakarta.mail.internet.MimeMessage;
import jakarta.mail.internet.MimeMultipart;
import jakarta.mail.util.ByteArrayDataSource;

import java.util.Properties;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Envoi d'e-mails via SMTP. En test : MailHog (localhost:1025), interface http://localhost:8025 */
public class MailService {

    private final Session session;
    private final String from;
    private final ExecutorService executor = Executors.newFixedThreadPool(2);

    public MailService() {
        Properties p = new Properties();
        p.put("mail.smtp.host", env("MAIL_HOST", "localhost"));
        p.put("mail.smtp.port", env("MAIL_PORT", "1025"));
        p.put("mail.smtp.auth", "false");
        this.session = Session.getInstance(p);
        this.from = env("MAIL_FROM", "ventes@pme.local");
    }

    private static String env(String key, String def) {
        String v = System.getenv(key);
        return (v == null || v.isBlank()) ? def : v;
    }

    // Envoi immédiat : si ça échoue, on le sait tout de suite
    public void envoyer(String to, String sujet, String corps, byte[] pdf, String nomPdf) throws MessagingException {
        MimeMessage msg = new MimeMessage(session);
        msg.setFrom(new InternetAddress(from));
        msg.setRecipients(Message.RecipientType.TO, InternetAddress.parse(to));
        msg.setSubject(sujet, "UTF-8");

        MimeBodyPart texte = new MimeBodyPart();
        texte.setText(corps, "UTF-8");
        Multipart contenu = new MimeMultipart();
        contenu.addBodyPart(texte);

        if (pdf != null) {
            MimeBodyPart piece = new MimeBodyPart();
            piece.setDataHandler(new DataHandler(new ByteArrayDataSource(pdf, "application/pdf")));
            piece.setFileName(nomPdf);
            contenu.addBodyPart(piece);
        }
        msg.setContent(contenu);
        Transport.send(msg);
    }

    // Envoi en arrière-plan (utile pour les relances automatiques)
    public CompletableFuture<Void> envoyerAsync(String to, String sujet, String corps, byte[] pdf, String nomPdf) {
        return CompletableFuture.runAsync(() -> {
            try {
                envoyer(to, sujet, corps, pdf, nomPdf);
            } catch (MessagingException e) {
                throw new CompletionException(e);
            }
        }, executor);
    }

    public void close() {
        executor.shutdown();
    }
}