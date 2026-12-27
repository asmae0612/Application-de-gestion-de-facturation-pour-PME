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

public class MailService {

    private final Session session;
    private final String from;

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

    public void envoyer(String to, String sujet, String corps, byte[] pdf, String nomPdf)
            throws MessagingException {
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
}