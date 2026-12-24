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
import com.pme.domain.Devis;
import com.pme.domain.DevisLigne;
import com.pme.exception.AppException;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.util.List;

public class DevisPdfService {

    public byte[] generer(Devis d, String nomClient) {
        if (d == null) {
            throw new AppException(400, "Devis obligatoire pour la génération PDF");
        }

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document doc = new Document(PageSize.A4, 40, 40, 50, 50);
        try {
            PdfWriter.getInstance(doc, out);
            doc.open();

            Font titre = new Font(Font.HELVETICA, 20, Font.BOLD);
            Font gras = new Font(Font.HELVETICA, 11, Font.BOLD);
            Font normal = new Font(Font.HELVETICA, 10);

            doc.add(new Paragraph("DEVIS " + safe(d.getNumero()), titre));
            doc.add(new Paragraph("Client : " + safe(nomClient), normal));
            doc.add(new Paragraph("Date d'établissement : " + safe(d.getDateEtablissement()), normal));
            doc.add(new Paragraph("Valable jusqu'au : " + safe(d.getDateValidite()), normal));
            doc.add(new Paragraph("Version : v" + (d.getVersionCourante() == null ? 1 : d.getVersionCourante()), normal));
            doc.add(new Paragraph(" "));

            PdfPTable table = new PdfPTable(new float[]{1.3f, 3.7f, 1, 1.8f, 1.3f, 1.3f, 1.8f});
            table.setWidthPercentage(100);
            for (String h : new String[]{"Type", "Désignation", "Qté", "Prix unit.", "Remise %", "TVA %", "Total HT"}) {
                PdfPCell c = new PdfPCell(new Phrase(h, gras));
                c.setBackgroundColor(Color.LIGHT_GRAY);
                table.addCell(c);
            }

            List<DevisLigne> lignes = d.getLignes();
            if (lignes != null) {
                for (DevisLigne l : lignes) {
                    String type = l.getServiceId() != null ? "Service" : "Produit";
                    table.addCell(new Phrase(type, normal));
                    table.addCell(new Phrase(safe(l.getDesignation()), normal));
                    table.addCell(new Phrase(safe(l.getQuantite()), normal));
                    table.addCell(new Phrase(money(l.getPrixUnitaire()), normal));
                    table.addCell(new Phrase(safe(l.getRemise() == null ? BigDecimal.ZERO : l.getRemise()), normal));
                    table.addCell(new Phrase(safe(l.getTauxTva() == null ? BigDecimal.ZERO : l.getTauxTva()), normal));
                    table.addCell(new Phrase(money(l.getTotalHt()), normal));
                }
            }
            doc.add(table);
            doc.add(new Paragraph(" "));

            doc.add(new Paragraph("Total HT : " + money(d.getTotalHt()), normal));
            doc.add(new Paragraph("TVA : " + money(d.getTotalTva()), normal));
            doc.add(new Paragraph("Total TTC : " + money(d.getTotalTtc()), gras));

            if (d.getNotes() != null && !d.getNotes().isBlank()) {
                doc.add(new Paragraph(" "));
                doc.add(new Paragraph("Notes : " + d.getNotes(), normal));
            }

            doc.close();
            return out.toByteArray();
        } catch (DocumentException e) {
            throw new AppException(500, "Erreur génération PDF devis : " + e.getMessage());
        }
    }

    private static String safe(Object v) {
        return v == null ? "-" : String.valueOf(v);
    }

    private static String money(BigDecimal v) {
        return String.format("%.2f DH", v == null ? BigDecimal.ZERO : v);
    }
}