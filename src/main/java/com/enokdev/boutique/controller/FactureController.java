package com.enokdev.boutique.controller;

import com.enokdev.boutique.dto.VenteResponse;
import com.enokdev.boutique.service.FacturePdfService;
import com.enokdev.boutique.service.VenteService;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * Facture PDF partageable (issue #14 — F6).
 *
 * <p>Produit la facture PDF d'une vente validée via {@link FacturePdfService}.
 * Deux usages :</p>
 * <ul>
 *   <li>{@code /factures/{venteId}/pdf} — téléchargement (pièce jointe), format
 *       {@code A5} (défaut) ou {@code A4} via {@code ?format=} ;</li>
 *   <li>{@code /factures/{venteId}/preview} — affichage en ligne (aperçu /
 *       impression navigateur).</li>
 * </ul>
 *
 * <p>Le partage WhatsApp est un simple lien {@code wa.me} construit côté vue
 * (détail de la vente) : rien n'est envoyé depuis le serveur.</p>
 */
@Controller
@RequestMapping("/factures")
@RequiredArgsConstructor
@Log4j2
public class FactureController {

    private final FacturePdfService facturePdfService;
    private final VenteService venteService;

    @GetMapping("/{venteId}/pdf")
    public ResponseEntity<byte[]> telechargerPdf(
            @PathVariable(name = "venteId") Long venteId,
            @RequestParam(name = "format", required = false) String format) {
        return genererReponse(venteId, format, true);
    }

    @GetMapping("/{venteId}/preview")
    public ResponseEntity<byte[]> apercuPdf(
            @PathVariable(name = "venteId") Long venteId,
            @RequestParam(name = "format", required = false) String format) {
        return genererReponse(venteId, format, false);
    }

    private ResponseEntity<byte[]> genererReponse(Long venteId, String format, boolean telechargement) {
        log.info("Génération de la facture PDF pour la vente ID {} (format={}, téléchargement={})",
                venteId, format, telechargement);
        try {
            VenteResponse vente = venteService.getVenteById(venteId);
            FacturePdfService.FormatFacture formatFacture = FacturePdfService.FormatFacture.from(format);
            byte[] pdf = facturePdfService.generateFacture(vente, formatFacture);

            String base = vente.getNumeroFacture() != null && !vente.getNumeroFacture().isBlank()
                    ? vente.getNumeroFacture()
                    : "vente-" + venteId;
            String filename = "facture-" + base + ".pdf";

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_PDF);
            headers.setContentDisposition(
                    (telechargement ? ContentDisposition.attachment() : ContentDisposition.inline())
                            .filename(filename)
                            .build());
            return ResponseEntity.ok().headers(headers).body(pdf);
        } catch (EntityNotFoundException e) {
            log.warn("Facture PDF demandée pour une vente inexistante ID {}", venteId);
            return ResponseEntity.notFound().build();
        } catch (Exception e) {
            log.error("Erreur lors de la génération de la facture PDF pour la vente ID {}", venteId, e);
            return ResponseEntity.internalServerError().build();
        }
    }
}
