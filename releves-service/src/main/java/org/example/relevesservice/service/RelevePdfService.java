package org.example.relevesservice.service;

import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.example.relevesservice.entities.LigneReleve;
import org.example.relevesservice.entities.Releve;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;

@Service
public class RelevePdfService {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final Font TITRE  = new Font(Font.HELVETICA, 18, Font.BOLD, new Color(13, 71, 161));
    private static final Font GRAS   = new Font(Font.HELVETICA, 10, Font.BOLD);
    private static final Font NORMAL = new Font(Font.HELVETICA, 10);
    private static final Font ENTETE = new Font(Font.HELVETICA, 10, Font.BOLD, Color.WHITE);

    public byte[] generer(Releve releve, String nomClient) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document doc = new Document(PageSize.A4, 40, 40, 40, 40);
        PdfWriter.getInstance(doc, out);
        doc.open();

        // En-tête
        doc.add(new Paragraph("E-Bank — Relevé de compte", TITRE));
        doc.add(new Paragraph("Période : " + releve.getMois(), GRAS));
        doc.add(new Paragraph(" "));
        doc.add(new Paragraph("Titulaire : " + nomClient, NORMAL));
        doc.add(new Paragraph("Compte : " + releve.getAccountId(), NORMAL));
        doc.add(new Paragraph("Type : " + releve.getAccountType(), NORMAL));
        doc.add(new Paragraph(" "));
        doc.add(new Paragraph("Solde d'ouverture : " + montant(releve.getSoldeOuverture()) + " MAD", GRAS));
        doc.add(new Paragraph(" "));

        // Tableau des opérations
        PdfPTable table = new PdfPTable(new float[]{2, 5, 2, 2});
        table.setWidthPercentage(100);
        for (String h : new String[]{"Date", "Description", "Débit", "Crédit"}) {
            PdfPCell c = new PdfPCell(new Phrase(h, ENTETE));
            c.setBackgroundColor(new Color(13, 71, 161));
            c.setPadding(5);
            table.addCell(c);
        }
        if (releve.getLignes().isEmpty()) {
            PdfPCell vide = new PdfPCell(new Phrase("Aucune opération ce mois-ci", NORMAL));
            vide.setColspan(4);
            vide.setPadding(5);
            table.addCell(vide);
        }
        for (LigneReleve l : releve.getLignes()) {
            boolean credit = "CREDIT".equals(l.getType());
            table.addCell(cellule(l.getOperationDate().format(DATE), Element.ALIGN_LEFT));
            table.addCell(cellule(l.getDescription(), Element.ALIGN_LEFT));
            table.addCell(cellule(credit ? "" : montant(l.getAmount()), Element.ALIGN_RIGHT));
            table.addCell(cellule(credit ? montant(l.getAmount()) : "", Element.ALIGN_RIGHT));
        }
        // Ligne des totaux
        PdfPCell total = new PdfPCell(new Phrase("Totaux (" + releve.getNombreOperations() + " opérations)", GRAS));
        total.setColspan(2);
        total.setPadding(5);
        table.addCell(total);
        table.addCell(cellule(montant(releve.getTotalDebits()), Element.ALIGN_RIGHT));
        table.addCell(cellule(montant(releve.getTotalCredits()), Element.ALIGN_RIGHT));
        doc.add(table);

        doc.add(new Paragraph(" "));
        doc.add(new Paragraph("Solde de clôture : " + montant(releve.getSoldeCloture()) + " MAD", GRAS));
        doc.add(new Paragraph(" "));
        doc.add(new Paragraph("Document généré automatiquement par le batch mensuel E-Bank le "
                + releve.getDateGeneration(), new Font(Font.HELVETICA, 8, Font.ITALIC, Color.GRAY)));

        doc.close();
        return out.toByteArray();
    }

    private PdfPCell cellule(String texte, int alignement) {
        PdfPCell c = new PdfPCell(new Phrase(texte, NORMAL));
        c.setHorizontalAlignment(alignement);
        c.setPadding(5);
        return c;
    }

    private String montant(BigDecimal v) {
        return String.format("%,.2f", v);
    }
}