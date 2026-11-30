package com.enokdev.boutique.service;

import com.enokdev.boutique.dto.DevisResponse;
import com.enokdev.boutique.dto.LigneDevisDto;
import com.itextpdf.text.BaseColor;
import com.itextpdf.text.Chunk;
import com.itextpdf.text.Document;
import com.itextpdf.text.DocumentException;
import com.itextpdf.text.Element;
import com.itextpdf.text.Font;
import com.itextpdf.text.FontFactory;
import com.itextpdf.text.PageSize;
import com.itextpdf.text.Paragraph;
import com.itextpdf.text.Phrase;
import com.itextpdf.text.pdf.PdfPCell;
import com.itextpdf.text.pdf.PdfPTable;
import com.itextpdf.text.pdf.PdfWriter;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

/**
 * Impression / PDF d'un devis (issue #16 — F10), avec la bibliothèque iText
 * déjà utilisée par le projet (cf. {@link EtiquetteService},
 * {@code RapportController}).
 *
 * <p>Le document porte la mention « DEVIS » (et non « Facture ») et rappelle
 * qu'il n'engage ni le stock ni la comptabilité tant qu'il n'est pas transformé.</p>
 */
@Service
public class DevisPdfService {

    public byte[] genererDevisPdf(DevisResponse devis) {
        if (devis == null) {
            throw new IllegalArgumentException("Le devis est obligatoire");
        }

        Document document = new Document(PageSize.A4);
        ByteArrayOutputStream baos = new ByteArrayOutputStream();

        Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18);
        Font boldFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12);
        Font normalFont = FontFactory.getFont(FontFactory.HELVETICA, 12);
        Font petitFont = FontFactory.getFont(FontFactory.HELVETICA_OBLIQUE, 10, BaseColor.DARK_GRAY);

        try {
            PdfWriter.getInstance(document, baos);
            document.open();

            Paragraph titre = new Paragraph("DEVIS " + safe(devis.getReference()), titleFont);
            titre.setAlignment(Element.ALIGN_CENTER);
            titre.setSpacingAfter(16);
            document.add(titre);

            Paragraph infos = new Paragraph();
            infos.add(new Chunk("Date : ", boldFont));
            infos.add(new Chunk(safe(devis.getDateDevisFormatted()) + "\n", normalFont));
            if (devis.getDateExpirationFormatted() != null) {
                infos.add(new Chunk("Valable jusqu'au : ", boldFont));
                infos.add(new Chunk(devis.getDateExpirationFormatted() + "\n", normalFont));
            }
            infos.add(new Chunk("Client : ", boldFont));
            infos.add(new Chunk(safe(devis.getNomClient()) + "\n", normalFont));
            infos.add(new Chunk("Statut : ", boldFont));
            infos.add(new Chunk(safe(devis.getStatutLibelle()) + "\n", normalFont));
            infos.setSpacingAfter(16);
            document.add(infos);

            PdfPTable table = new PdfPTable(4);
            table.setWidthPercentage(100);
            table.setWidths(new float[]{45f, 20f, 15f, 20f});

            Font headerFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, BaseColor.WHITE);
            BaseColor headerBackground = new BaseColor(51, 51, 51);
            for (String header : new String[]{"Produit", "Prix unitaire", "Qté", "Total"}) {
                PdfPCell cell = new PdfPCell(new Phrase(header, headerFont));
                cell.setBackgroundColor(headerBackground);
                cell.setPadding(5);
                cell.setHorizontalAlignment(Element.ALIGN_CENTER);
                table.addCell(cell);
            }

            if (devis.getLignesDevis() != null) {
                for (LigneDevisDto ligne : devis.getLignesDevis()) {
                    String nom = ligne.getProduit() != null ? ligne.getProduit().getNom() : "—";
                    PdfPCell c = new PdfPCell(new Phrase(safe(nom)));
                    c.setHorizontalAlignment(Element.ALIGN_LEFT);
                    table.addCell(c);

                    c = new PdfPCell(new Phrase(formaterMontant(ligne.getPrixUnitaire()) + " FCFA"));
                    c.setHorizontalAlignment(Element.ALIGN_RIGHT);
                    table.addCell(c);

                    c = new PdfPCell(new Phrase(String.valueOf(ligne.getQuantite())));
                    c.setHorizontalAlignment(Element.ALIGN_CENTER);
                    table.addCell(c);

                    c = new PdfPCell(new Phrase(formaterMontant(ligne.getMontantTotal()) + " FCFA"));
                    c.setHorizontalAlignment(Element.ALIGN_RIGHT);
                    table.addCell(c);
                }
            }
            document.add(table);

            Paragraph total = new Paragraph("Total : " + formaterMontant(devis.getMontantTotal()) + " FCFA", boldFont);
            total.setAlignment(Element.ALIGN_RIGHT);
            total.setSpacingBefore(12);
            document.add(total);

            Paragraph mention = new Paragraph(
                    "Ce devis est une proposition de prix. Il n'engage ni le stock ni la "
                            + "comptabilité tant qu'il n'est pas transformé en facture.", petitFont);
            mention.setSpacingBefore(24);
            document.add(mention);

        } catch (DocumentException e) {
            throw new RuntimeException("Erreur lors de la génération du devis PDF", e);
        } finally {
            document.close();
        }

        return baos.toByteArray();
    }

    private static String safe(String s) {
        return s != null ? s : "";
    }

    /** Montant en FCFA (XOF), sans décimale, séparateur de milliers par espace. */
    private String formaterMontant(BigDecimal montant) {
        if (montant == null) {
            return "0";
        }
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.FRANCE);
        symbols.setGroupingSeparator(' ');
        DecimalFormat format = new DecimalFormat("#,##0", symbols);
        return format.format(montant);
    }
}
