package com.pme.service;

import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Font;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.pme.domain.Facture;
import com.pme.domain.FactureLigne;
import com.pme.exception.AppException;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.util.List;

/** Génère le PDF d'une facture ou d'un avoir avec OpenPDF. */
public class FacturePdfService {

    private final Font titre;
    private final Font gras;
    private final Font normal;

    public FacturePdfService() {
        this.titre = new Font(Font.HELVETICA, 20, Font.BOLD);
        this.gras = new Font(Font.HELVETICA, 11, Font.BOLD);
        this.normal = new Font(Font.HELVETICA, 10);
    }

    public byte[] generer(Facture f, String nomClient) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document doc = new Document(PageSize.A4, 40, 40, 50, 50);
        try {
            PdfWriter.getInstance(doc, out);
            doc.open();

            boolean avoir = estAvoir(f);
            ajouterEntete(doc, f, nomClient, avoir);
            ajouterTableau(doc, f, avoir);
            ajouterTotaux(doc, f, avoir);

            doc.close();
            return out.toByteArray();
        } catch (DocumentException e) {
            throw new AppException(500, "Erreur génération PDF facture : " + e.getMessage());
        }
    }

    private boolean estAvoir(Facture f) {
        return "AVOIR".equals(f.getType())
                || (f.getNumero() != null && f.getNumero().startsWith("AV"));
    }

    private void ajouterEntete(Document doc, Facture f, String nomClient, boolean avoir)
            throws DocumentException {
        doc.add(new Paragraph((avoir ? "AVOIR " : "FACTURE ") + f.getNumero(), titre));
        doc.add(new Paragraph("Client : " + nomClient, normal));
        doc.add(new Paragraph("Date d'émission : " + f.getDateEmission(), normal));
        if (!avoir && f.getDateEcheance() != null) {
            doc.add(new Paragraph("Date limite de paiement : " + f.getDateEcheance(), normal));
        }
        doc.add(new Paragraph(" "));
    }

    private void ajouterTableau(Document doc, Facture f, boolean avoir) throws DocumentException {
        PdfPTable table = new PdfPTable(new float[]{4, 1, 2, 1.5f, 1.5f, 2});
        table.setWidthPercentage(100);

        for (String h : new String[]{"Désignation", "Qté", "Prix unit.", "Remise %", "TVA %", "Total HT"}) {
            PdfPCell cellule = new PdfPCell(new Phrase(h, gras));
            cellule.setBackgroundColor(Color.LIGHT_GRAY);
            table.addCell(cellule);
        }

        List<FactureLigne> lignes = f.getLignes();
        if (lignes != null && !lignes.isEmpty()) {
            for (FactureLigne l : lignes) {
                ajouterLigne(table,
                        String.valueOf(l.getDesignation()),
                        String.valueOf(l.getQuantite()),
                        money(l.getPrixUnitaire()),
                        String.valueOf(l.getRemise()),
                        String.valueOf(l.getTauxTva()),
                        money(l.getTotalHt()));
            }
        } else if (avoir) {
            // Avoir sans ligne enregistrée : ligne récapitulative
            ajouterLigne(table, "Avoir - crédit client", "1", money(f.getMontantHt()),
                    "-", "-", money(f.getMontantHt()));
        }

        doc.add(table);
        doc.add(new Paragraph(" "));
    }

    private void ajouterLigne(PdfPTable table, String... valeurs) {
        for (String valeur : valeurs) {
            table.addCell(new Phrase(valeur, normal));
        }
    }

    private void ajouterTotaux(Document doc, Facture f, boolean avoir) throws DocumentException {
        doc.add(new Paragraph("Total HT : " + money(f.getMontantHt()), normal));
        doc.add(new Paragraph("TVA : " + money(f.getMontantTva()), normal));
        doc.add(new Paragraph("Total TTC : " + money(f.getMontantTtc()), gras));

        if (avoir) {
            doc.add(new Paragraph("Montant en faveur du client : " + money(f.getMontantTtc()), gras));
        } else {
            doc.add(new Paragraph("Déjà payé : " + money(f.getMontantPaye()), normal));
            doc.add(new Paragraph("Avoirs : " + money(f.getMontantAvoir()), normal));
            doc.add(new Paragraph("Reste à payer : " + money(f.getResteAPayer()), gras));
        }
    }

    private static String money(BigDecimal v) {
        return String.format("%.2f DH", v == null ? BigDecimal.ZERO : v);
    }
}