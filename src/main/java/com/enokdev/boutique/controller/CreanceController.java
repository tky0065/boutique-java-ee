package com.enokdev.boutique.controller;

import com.enokdev.boutique.dto.CreanceClientDto;
import com.enokdev.boutique.model.Utilisateur;
import com.enokdev.boutique.service.PaiementService;
import com.enokdev.boutique.service.RelanceCreances;
import com.enokdev.boutique.utils.RequiredPermission;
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
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Créances et relances (issue #15 — F8, issue #20 — F9).
 *
 * <p>La liste (consultation, tri, filtre, ancienneté) reste accessible aux
 * rôles qui encaissent (ADMIN, VENDEUR). L'export PDF de la liste de relance
 * est réservé au Gérant (ADMIN).</p>
 */
@Controller
@RequestMapping("/creances")
@RequiredArgsConstructor
@RequiredRole({Utilisateur.Role.VENDEUR, Utilisateur.Role.ADMIN})
@RequiredPermission("PAIEMENT_LIRE")
public class CreanceController {

    private final PaiementService paiementService;
    private final Logger log = LogManager.getLogger();

    @GetMapping
    public String listeCreances(
            @RequestParam(required = false, name = "tri") String tri,
            @RequestParam(required = false, name = "q") String q,
            Model model) {
        List<CreanceClientDto> creances = paiementService.creancesParClient(tri, q);
        BigDecimal total = creances.stream()
                .map(c -> c.getTotalCreance() != null ? c.getTotalCreance() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        model.addAttribute("creances", creances);
        model.addAttribute("totalGeneral", total);
        model.addAttribute("tri", RelanceCreances.normaliserTri(tri));
        model.addAttribute("q", q != null ? q : "");
        return "creances/liste";
    }

    /**
     * Export PDF de la liste de relance des créances (issue #20 — F9).
     * Réservé au Gérant (ADMIN) : la relance est une tâche de gestion.
     * Réutilise la pile iText existante (cf. {@code RapportController}).
     */
    @GetMapping("/pdf")
    @RequiredRole(Utilisateur.Role.ADMIN)
    public void exporterPdf(
            @RequestParam(required = false, name = "tri") String tri,
            @RequestParam(required = false, name = "q") String q,
            HttpServletResponse response) throws IOException {
        List<CreanceClientDto> creances = paiementService.creancesParClient(tri, q);
        BigDecimal total = creances.stream()
                .map(c -> c.getTotalCreance() != null ? c.getTotalCreance() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Document document = new Document(PageSize.A4);
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try {
            PdfWriter.getInstance(document, baos);
            document.open();

            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16);
            Paragraph title = new Paragraph("Relances des créances", titleFont);
            title.setAlignment(Element.ALIGN_CENTER);
            title.setSpacingAfter(10);
            document.add(title);

            Font normalFont = FontFactory.getFont(FontFactory.HELVETICA, 11);
            Paragraph sousTitre = new Paragraph(
                    "Édité le " + LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")),
                    normalFont);
            sousTitre.setAlignment(Element.ALIGN_CENTER);
            sousTitre.setSpacingAfter(16);
            document.add(sousTitre);

            PdfPTable table = new PdfPTable(5);
            table.setWidthPercentage(100);
            table.setWidths(new float[]{30f, 22f, 13f, 15f, 20f});

            Font headerFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, BaseColor.WHITE);
            BaseColor headerBackground = new BaseColor(51, 51, 51);
            for (String header : new String[]{"Client", "Téléphone", "Ventes dues", "Ancienneté", "Créance"}) {
                PdfPCell cell = new PdfPCell(new Phrase(header, headerFont));
                cell.setBackgroundColor(headerBackground);
                cell.setPadding(5);
                cell.setHorizontalAlignment(Element.ALIGN_CENTER);
                table.addCell(cell);
            }

            if (creances.isEmpty()) {
                PdfPCell vide = new PdfPCell(new Phrase("Aucune créance en cours.", normalFont));
                vide.setColspan(5);
                vide.setPadding(8);
                vide.setHorizontalAlignment(Element.ALIGN_CENTER);
                table.addCell(vide);
            } else {
                for (CreanceClientDto c : creances) {
                    table.addCell(celluleGauche(c.getClientNom()));
                    table.addCell(celluleGauche(
                            c.getClientTelephone() == null || c.getClientTelephone().isBlank()
                                    ? "—" : c.getClientTelephone()));
                    table.addCell(celluleCentre(String.valueOf(
                            c.getNombreVentes() != null ? c.getNombreVentes() : 0)));
                    table.addCell(celluleCentre(
                            (c.getAncienneteJours() != null ? c.getAncienneteJours() : 0) + " j"));
                    table.addCell(celluleDroite(
                            RelanceCreances.montantFcfa(c.getTotalCreance()) + " FCFA"));
                }
            }
            document.add(table);

            Font boldFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12);
            Paragraph totalPar = new Paragraph(
                    "Total dû : " + RelanceCreances.montantFcfa(total) + " FCFA", boldFont);
            totalPar.setAlignment(Element.ALIGN_RIGHT);
            totalPar.setSpacingBefore(14);
            document.add(totalPar);
        } catch (DocumentException e) {
            log.error("Erreur lors de la génération du PDF des relances", e);
            throw new RuntimeException("Erreur lors de la génération du PDF", e);
        } finally {
            document.close();
        }

        byte[] pdfBytes = baos.toByteArray();
        response.setContentType("application/pdf");
        String filename = "relances-creances-" +
                LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd")) + ".pdf";
        response.setHeader("Content-Disposition", "attachment; filename=" + filename);
        response.setContentLength(pdfBytes.length);
        response.getOutputStream().write(pdfBytes);
    }

    private PdfPCell celluleGauche(String texte) {
        return cellule(texte, Element.ALIGN_LEFT);
    }

    private PdfPCell celluleCentre(String texte) {
        return cellule(texte, Element.ALIGN_CENTER);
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
