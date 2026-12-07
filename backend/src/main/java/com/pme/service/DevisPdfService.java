package com.pme.service;

import com.lowagie.text.Document;
import com.lowagie.text.Font;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.pme.domain.Devis;
import com.pme.domain.DevisLigne;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;

/** Génère le PDF d'un devis avec OpenPDF. */
public class DevisPdfService {

    public byte[] generer(Devis d, String nomClient) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document doc = new Document(PageSize.A4, 40, 40, 50, 50);
        PdfWriter.getInstance(doc, out);
        doc.open();

        Font titre = new Font(Font.HELVETICA, 20, Font.BOLD);
        Font gras = new Font(Font.HELVETICA, 11, Font.BOLD);
        Font normal = new Font(Font.HELVETICA, 10);

        doc.add(new Paragraph("DEVIS " + d.getNumero(), titre));
        doc.add(new Paragraph("Client : " + nomClient, normal));
        doc.add(new Paragraph("Date d'établissement : " + d.getDateEtablissement(), normal));
        doc.add(new Paragraph("Valable jusqu'au : " + d.getDateValidite(), normal));
        doc.add(new Paragraph("Version : " + d.getVersionCourante(), normal));
        doc.add(new Paragraph(" "));

        PdfPTable table = new PdfPTable(new float[]{4, 1, 2, 1.5f, 1.5f, 2});
        table.setWidthPercentage(100);
        for (String h : new String[]{"Désignation", "Qté", "Prix unit.", "Remise %", "TVA %", "Total HT"}) {
            PdfPCell c = new PdfPCell(new Phrase(h, gras));
            c.setBackgroundColor(Color.LIGHT_GRAY);
            table.addCell(c);
        }
        for (DevisLigne l : d.getLignes()) {
            table.addCell(new Phrase(String.valueOf(l.getDesignation()), normal));
            table.addCell(new Phrase(String.valueOf(l.getQuantite()), normal));
            table.addCell(new Phrase(money(l.getPrixUnitaire()), normal));
            table.addCell(new Phrase(String.valueOf(l.getRemise()), normal));
            table.addCell(new Phrase(String.valueOf(l.getTauxTva()), normal));
            table.addCell(new Phrase(money(l.getTotalHt()), normal));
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
    }

    private static String money(BigDecimal v) {
        return String.format("%.2f DH", v == null ? BigDecimal.ZERO : v);
    }
}