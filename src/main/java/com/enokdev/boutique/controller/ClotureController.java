package com.enokdev.boutique.controller;

import com.enokdev.boutique.dto.EncaissementMoyenDto;
import com.enokdev.boutique.model.Utilisateur;
import com.enokdev.boutique.service.ClotureCaisse;
import com.enokdev.boutique.service.ClotureCaisseService;
import com.enokdev.boutique.service.RelanceCreances;
import com.enokdev.boutique.utils.RequiredRole;
import com.itextpdf.text.*;
import com.itextpdf.text.Font;
import com.itextpdf.text.pdf.PdfPCell;
import com.itextpdf.text.pdf.PdfPTable;
import com.itextpdf.text.pdf.PdfWriter;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Clôture de caisse journalière — rapport Z (issue #21 — F12).
 *
 * <p>Produit chaque soir une clôture fiable : encaissé du jour par moyen de
 * paiement, nombre de factures, total des ventes et crédits accordés, avec
 * impression et export PDF. Réservé au Gérant (ADMIN), comme l'écran Rapports :
 * la clôture consolide les recettes de tous les caissiers et expose les crédits
 * accordés, information de pilotage. Réutilise la pile iText existante
 * (cf. {@code RapportController}, {@code CreanceController}).</p>
 */
@Controller
@RequestMapping("/cloture")
@RequiredArgsConstructor
@RequiredRole(Utilisateur.Role.ADMIN)
public class ClotureController {

    private static final DateTimeFormatter JOUR_FR = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter EDITE_LE = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final ClotureCaisseService clotureCaisseService;
    private final Logger log = LogManager.getLogger();

    @GetMapping
    public String afficher(
            @RequestParam(required = false, name = "date")
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            Model model) {
        LocalDate aujourdhui = LocalDate.now();
        // Une clôture ne concerne jamais une journée future : on borne à aujourd'hui.
        LocalDate jour = (date != null && !date.isAfter(aujourdhui)) ? date : aujourdhui;
        ClotureCaisse.RapportZ rapport = clotureCaisseService.rapportDuJour(jour);

        model.addAttribute("date", jour);
        model.addAttribute("dateIso", jour.toString());
        model.addAttribute("dateLabel", jour.format(JOUR_FR));
        model.addAttribute("dateMax", aujourdhui.toString());
        model.addAttribute("estAujourdhui", jour.equals(aujourdhui));
        model.addAttribute("encaissements", rapport.encaissementsParMoyen());
        model.addAttribute("totalEncaisse", rapport.totalEncaisse());
        model.addAttribute("nombreFactures", rapport.nombreFactures());
        model.addAttribute("totalVentes", rapport.totalVentes());
        model.addAttribute("creditsAccordes", rapport.creditsAccordes());
        return "cloture/rapport-z";
    }

    /**
     * Export PDF du rapport Z du jour. Réutilise la pile iText existante ;
     * montants formatés via {@link RelanceCreances#montantFcfa} (XOF sans
     * décimale, espace ASCII compatible Helvetica/Cp1252).
     */
    @GetMapping("/pdf")
    public void exporterPdf(
            @RequestParam(required = false, name = "date")
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            HttpServletResponse response) throws IOException {
        LocalDate jour = date != null ? date : LocalDate.now();
        ClotureCaisse.RapportZ rapport = clotureCaisseService.rapportDuJour(jour);

        Document document = new Document(PageSize.A4);
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try {
            PdfWriter.getInstance(document, baos);
            document.open();

            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16);
            Paragraph title = new Paragraph("Clôture de caisse — Rapport Z", titleFont);
            title.setAlignment(Element.ALIGN_CENTER);
            title.setSpacingAfter(6);
            document.add(title);

            Font normalFont = FontFactory.getFont(FontFactory.HELVETICA, 11);
            Paragraph sousTitre = new Paragraph("Journée du " + jour.format(JOUR_FR), normalFont);
            sousTitre.setAlignment(Element.ALIGN_CENTER);
            sousTitre.setSpacingAfter(16);
            document.add(sousTitre);

            // --- Encaissé du jour par moyen de paiement ---
            Font boldFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12);
            Paragraph encTitre = new Paragraph("Encaissé du jour par moyen de paiement", boldFont);
            encTitre.setSpacingAfter(8);
            document.add(encTitre);

            PdfPTable table = new PdfPTable(2);
            table.setWidthPercentage(100);
            table.setWidths(new float[]{70f, 30f});

            Font headerFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, BaseColor.WHITE);
            BaseColor headerBackground = new BaseColor(51, 51, 51);
            for (String header : new String[]{"Moyen de paiement", "Montant"}) {
                PdfPCell cell = new PdfPCell(new Phrase(header, headerFont));
                cell.setBackgroundColor(headerBackground);
                cell.setPadding(5);
                cell.setHorizontalAlignment(Element.ALIGN_CENTER);
                table.addCell(cell);
            }

            for (EncaissementMoyenDto ligne : rapport.encaissementsParMoyen()) {
                table.addCell(celluleGauche(ligne.getLibelle()));
                table.addCell(celluleDroite(RelanceCreances.montantFcfa(ligne.getMontant()) + " FCFA"));
            }

            // Ligne de total encaissé.
            PdfPCell totalLabel = new PdfPCell(new Phrase("Total encaissé", boldFont));
            totalLabel.setPadding(5);
            totalLabel.setHorizontalAlignment(Element.ALIGN_LEFT);
            table.addCell(totalLabel);
            PdfPCell totalValeur = new PdfPCell(new Phrase(
                    RelanceCreances.montantFcfa(rapport.totalEncaisse()) + " FCFA", boldFont));
            totalValeur.setPadding(5);
            totalValeur.setHorizontalAlignment(Element.ALIGN_RIGHT);
            table.addCell(totalValeur);
            document.add(table);

            // --- Synthèse des ventes du jour ---
            Paragraph syntTitre = new Paragraph("Ventes du jour", boldFont);
            syntTitre.setSpacingBefore(18);
            syntTitre.setSpacingAfter(8);
            document.add(syntTitre);

            PdfPTable synth = new PdfPTable(2);
            synth.setWidthPercentage(100);
            synth.setWidths(new float[]{70f, 30f});
            ajouterLigneSynthese(synth, "Nombre de factures",
                    String.valueOf(rapport.nombreFactures()), normalFont);
            ajouterLigneSynthese(synth, "Total des ventes",
                    RelanceCreances.montantFcfa(rapport.totalVentes()) + " FCFA", normalFont);
            ajouterLigneSynthese(synth, "Crédits accordés",
                    RelanceCreances.montantFcfa(rapport.creditsAccordes()) + " FCFA", normalFont);
            document.add(synth);

            Paragraph pied = new Paragraph(
                    "Édité le " + LocalDateTime.now().format(EDITE_LE), normalFont);
            pied.setAlignment(Element.ALIGN_RIGHT);
            pied.setSpacingBefore(20);
            document.add(pied);
        } catch (DocumentException e) {
            log.error("Erreur lors de la génération du PDF du rapport Z", e);
            throw new RuntimeException("Erreur lors de la génération du PDF", e);
        } finally {
            // Ne fermer que si le document a été ouvert : fermer un document vide
            // (échec avant open()) lèverait une exception masquant la cause réelle.
            if (document.isOpen()) {
                document.close();
            }
        }

        byte[] pdfBytes = baos.toByteArray();
        response.setContentType("application/pdf");
        String filename = "cloture-caisse-" +
                jour.format(DateTimeFormatter.ofPattern("yyyy-MM-dd")) + ".pdf";
        response.setHeader("Content-Disposition", "attachment; filename=" + filename);
        response.setContentLength(pdfBytes.length);
        response.getOutputStream().write(pdfBytes);
    }

    private void ajouterLigneSynthese(PdfPTable table, String libelle, String valeur, Font font) {
        PdfPCell lab = new PdfPCell(new Phrase(libelle, font));
        lab.setPadding(5);
        lab.setHorizontalAlignment(Element.ALIGN_LEFT);
        table.addCell(lab);
        PdfPCell val = new PdfPCell(new Phrase(valeur, font));
        val.setPadding(5);
        val.setHorizontalAlignment(Element.ALIGN_RIGHT);
        table.addCell(val);
    }

    private PdfPCell celluleGauche(String texte) {
        return cellule(texte, Element.ALIGN_LEFT);
    }

    private PdfPCell celluleDroite(String texte) {
        return cellule(texte, Element.ALIGN_RIGHT);
    }

    private PdfPCell cellule(String texte, int alignement) {
        PdfPCell cell = new PdfPCell(new Phrase(texte != null ? texte : ""));
        cell.setPadding(4);
        cell.setHorizontalAlignment(alignement);
        return cell;
    }
}
