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

/** Génère le PDF d'une facture avec OpenPDF. */
public class FacturePdfService {

    public byte[] generer(Facture f, String nomClient) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document doc = new Document(PageSize.A4, 40, 40, 50, 50);
        try {
            PdfWriter.getInstance(doc, out);
            doc.open();

            Font titre = new Font(Font.HELVETICA, 20, Font.BOLD);
            Font gras = new Font(Font.HELVETICA, 11, Font.BOLD);
            Font normal = new Font(Font.HELVETICA, 10);

            doc.add(new Paragraph(("AVOIR".equals(f.getType()) ? "AVOIR " : "FACTURE ") + f.getNumero(), titre));
            doc.add(new Paragraph("Client : " + nomClient, normal));
            doc.add(new Paragraph("Date d'émission : " + f.getDateEmission(), normal));
            if (f.getDateEcheance() != null)
                doc.add(new Paragraph("Date limite de paiement : " + f.getDateEcheance(), normal));
            doc.add(new Paragraph(" "));

            PdfPTable table = new PdfPTable(new float[]{4, 1, 2, 1.5f, 1.5f, 2});
            table.setWidthPercentage(100);
            for (String h : new String[]{"Désignation", "Qté", "Prix unit.", "Remise %", "TVA %", "Total HT"}) {
                PdfPCell c = new PdfPCell(new Phrase(h, gras));
                c.setBackgroundColor(Color.LIGHT_GRAY);
                table.addCell(c);
            }
            List<FactureLigne> lignes = f.getLignes();
            if (lignes != null) {
                for (FactureLigne l : lignes) {
                    table.addCell(new Phrase(String.valueOf(l.getDesignation()), normal));
                    table.addCell(new Phrase(String.valueOf(l.getQuantite()), normal));
                    table.addCell(new Phrase(money(l.getPrixUnitaire()), normal));
                    table.addCell(new Phrase(String.valueOf(l.getRemise()), normal));
                    table.addCell(new Phrase(String.valueOf(l.getTauxTva()), normal));
                    table.addCell(new Phrase(money(l.getTotalHt()), normal));
                }
            }
            doc.add(table);
            doc.add(new Paragraph(" "));

            doc.add(new Paragraph("Total HT : " + money(f.getMontantHt()), normal));
            doc.add(new Paragraph("TVA : " + money(f.getMontantTva()), normal));
            doc.add(new Paragraph("Total TTC : " + money(f.getMontantTtc()), gras));
            if (!"AVOIR".equals(f.getType())) {
                doc.add(new Paragraph("Déjà payé : " + money(f.getMontantPaye()), normal));
                doc.add(new Paragraph("Avoirs : " + money(f.getMontantAvoir()), normal));
                doc.add(new Paragraph("Reste à payer : " + money(f.getResteAPayer()), gras));
            }

            doc.close();
            return out.toByteArray();
        } catch (DocumentException e) {
            throw new AppException(500, "Erreur génération PDF facture : " + e.getMessage());
        }
    }

    private static String money(BigDecimal v) {
        return String.format("%.2f DH", v == null ? BigDecimal.ZERO : v);
    }
}