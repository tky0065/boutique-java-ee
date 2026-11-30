package com.enokdev.boutique.service;

import com.enokdev.boutique.dto.LigneVenteDto;
import com.enokdev.boutique.dto.VenteResponse;
import com.itextpdf.text.*;
import com.itextpdf.text.pdf.PdfPCell;
import com.itextpdf.text.pdf.PdfPTable;
import com.itextpdf.text.pdf.PdfWriter;
import com.itextpdf.text.pdf.draw.LineSeparator;
import lombok.extern.log4j.Log4j2;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Locale;

/**
 * Génère une <b>facture PDF soignée</b> (issue #14 — F6) à partir des données
 * d'une vente déjà validée ({@link VenteResponse}).
 *
 * <p>Réutilise la pile iText 5 déjà présente dans le projet (identique aux
 * exports de rapports). La facture reprend le numéro {@code FAC-AAAA-NNNNN}
 * (issue #6 — F4), le client (issue #7 — F7), les lignes, le total en FCFA
 * (XOF) et des mentions légales. Elle est générée au format <b>A5</b> par
 * défaut (économique, idéal pour le partage) ou <b>A4</b>, les deux
 * s'imprimant correctement.</p>
 *
 * <p>Le PDF est produit en mémoire et renvoyé sous forme de {@code byte[]} :
 * le contrôleur décide ensuite de le télécharger, l'afficher ou en proposer
 * le partage (WhatsApp).</p>
 */
@Service
@Log4j2
public class FacturePdfService {

    /** Formats d'impression supportés (critère d'acceptation : A5 et A4). */
    public enum FormatFacture {
        A5(PageSize.A5),
        A4(PageSize.A4);

        private final Rectangle pageSize;

        FormatFacture(Rectangle pageSize) {
            this.pageSize = pageSize;
        }

        public Rectangle pageSize() {
            return pageSize;
        }

        /** Analyse tolérante d'un paramètre externe ; repli sur A5. */
        public static FormatFacture from(String valeur) {
            if (valeur == null) {
                return A5;
            }
            try {
                return FormatFacture.valueOf(valeur.trim().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException e) {
                return A5;
            }
        }
    }

    /**
     * Nom de la boutique affiché en en-tête. Surchargeable via la propriété
     * système {@code boutique.nom} (aucun écran de configuration n'existe
     * encore ; cohérent avec le ticket qui code « BOUTIQUE »).
     */
    private static final String NOM_BOUTIQUE =
            System.getProperty("boutique.nom", "BOUTIQUE");

    private static final String LOGO_CLASSPATH = "pdf/logo.png";

    private static final BaseColor BRAND = new BaseColor(0x1F, 0x3A, 0x5F);
    private static final BaseColor LIGNE_ALT = new BaseColor(0xF2, 0xF4, 0xF7);

    private final Font fontTitre = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 20, BRAND);
    private final Font fontFacture = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 14, BaseColor.BLACK);
    private final Font fontNormal = FontFactory.getFont(FontFactory.HELVETICA, 9, BaseColor.DARK_GRAY);
    private final Font fontGras = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, BaseColor.BLACK);
    private final Font fontEntete = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, BaseColor.WHITE);
    private final Font fontTotal = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, BRAND);
    private final Font fontPied = FontFactory.getFont(FontFactory.HELVETICA, 7, BaseColor.GRAY);

    /**
     * Génère la facture PDF pour une vente.
     *
     * @param vente  données de la vente validée
     * @param format A5 ou A4 ; {@code null} ⇒ A5
     * @return octets du PDF (commence par {@code %PDF})
     */
    public byte[] generateFacture(VenteResponse vente, FormatFacture format) {
        FormatFacture f = format != null ? format : FormatFacture.A5;
        log.info("Génération de la facture PDF (format {}) pour la vente ID {}", f, vente.getId());

        Document document = new Document(f.pageSize(), 36, 36, 36, 36);
        ByteArrayOutputStream baos = new ByteArrayOutputStream();

        try {
            PdfWriter.getInstance(document, baos);
            document.open();

            ajouterEntete(document, vente);
            ajouterInfosClient(document, vente);
            ajouterLignes(document, vente);
            ajouterTotaux(document, vente);
            ajouterPied(document);

            document.close();
            log.info("Facture PDF générée avec succès pour la vente ID {}", vente.getId());
            return baos.toByteArray();
        } catch (DocumentException e) {
            log.error("Erreur lors de la génération de la facture PDF pour la vente ID {}", vente.getId(), e);
            throw new RuntimeException("Erreur lors de la génération de la facture PDF", e);
        }
    }

    private void ajouterEntete(Document document, VenteResponse vente) throws DocumentException {
        PdfPTable entete = new PdfPTable(2);
        entete.setWidthPercentage(100);
        entete.setWidths(new float[]{1f, 2f});

        // Logo (optionnel : si l'image est absente du classpath, on garde le texte seul)
        PdfPCell celluleLogo = new PdfPCell();
        celluleLogo.setBorder(Rectangle.NO_BORDER);
        celluleLogo.setVerticalAlignment(Element.ALIGN_MIDDLE);
        Image logo = chargerLogo();
        if (logo != null) {
            logo.scaleToFit(60, 60);
            celluleLogo.addElement(logo);
        } else {
            // Logo absent : la cellule reste vide, le nom de la boutique figure
            // déjà dans la cellule de titre à droite (pas de doublon).
            celluleLogo.addElement(new Phrase(" ", fontNormal));
        }
        entete.addCell(celluleLogo);

        // Bloc titre à droite
        PdfPCell celluleTitre = new PdfPCell();
        celluleTitre.setBorder(Rectangle.NO_BORDER);
        celluleTitre.setHorizontalAlignment(Element.ALIGN_RIGHT);
        Paragraph nom = new Paragraph(NOM_BOUTIQUE, fontTitre);
        nom.setAlignment(Element.ALIGN_RIGHT);
        Paragraph facture = new Paragraph("FACTURE", fontFacture);
        facture.setAlignment(Element.ALIGN_RIGHT);
        celluleTitre.addElement(nom);
        celluleTitre.addElement(facture);
        entete.addCell(celluleTitre);

        document.add(entete);

        LineSeparator ligne = new LineSeparator();
        ligne.setLineColor(BRAND);
        Chunk trait = new Chunk(ligne);
        Paragraph pTrait = new Paragraph(trait);
        pTrait.setSpacingBefore(6);
        pTrait.setSpacingAfter(10);
        document.add(pTrait);
    }

    private void ajouterInfosClient(Document document, VenteResponse vente) throws DocumentException {
        PdfPTable infos = new PdfPTable(2);
        infos.setWidthPercentage(100);
        infos.setWidths(new float[]{1f, 1f});
        infos.setSpacingAfter(12);

        // Colonne gauche : facture / date / vendeur
        PdfPCell gauche = new PdfPCell();
        gauche.setBorder(Rectangle.NO_BORDER);
        gauche.addElement(ligneInfo("N° Facture : ", numeroAffiche(vente)));
        if (vente.getDateVenteFormatted() != null) {
            gauche.addElement(ligneInfo("Date : ", vente.getDateVenteFormatted()));
        }
        if (vente.getUtilisateurNomComplet() != null) {
            gauche.addElement(ligneInfo("Vendeur : ", vente.getUtilisateurNomComplet()));
        }
        infos.addCell(gauche);

        // Colonne droite : client
        PdfPCell droite = new PdfPCell();
        droite.setBorder(Rectangle.NO_BORDER);
        droite.addElement(new Paragraph("Facturé à", fontGras));
        droite.addElement(new Paragraph(
                vente.getNomClient() != null ? vente.getNomClient() : "Client de passage", fontNormal));
        if (vente.getClientTelephone() != null && !vente.getClientTelephone().isBlank()) {
            droite.addElement(new Paragraph("Tél : " + vente.getClientTelephone(), fontNormal));
        }
        infos.addCell(droite);

        document.add(infos);
    }

    private void ajouterLignes(Document document, VenteResponse vente) throws DocumentException {
        PdfPTable table = new PdfPTable(4);
        table.setWidthPercentage(100);
        table.setWidths(new float[]{5f, 1.2f, 2f, 2f});
        table.setSpacingAfter(10);

        ajouterCelluleEntete(table, "Article", Element.ALIGN_LEFT);
        ajouterCelluleEntete(table, "Qté", Element.ALIGN_CENTER);
        ajouterCelluleEntete(table, "P.U.", Element.ALIGN_RIGHT);
        ajouterCelluleEntete(table, "Total", Element.ALIGN_RIGHT);
        table.setHeaderRows(1);

        boolean alterne = false;
        if (vente.getLignesVente() != null) {
            for (LigneVenteDto ligne : vente.getLignesVente()) {
                BaseColor fond = alterne ? LIGNE_ALT : BaseColor.WHITE;
                alterne = !alterne;

                ajouterCellule(table, nomArticle(ligne), Element.ALIGN_LEFT, fond);
                ajouterCellule(table, String.valueOf(ligne.getQuantite()), Element.ALIGN_CENTER, fond);
                ajouterCellule(table, formatMontant(ligne.getPrixUnitaire()), Element.ALIGN_RIGHT, fond);
                ajouterCellule(table, formatMontant(ligne.getMontantTotal()), Element.ALIGN_RIGHT, fond);
            }
        }

        document.add(table);
    }

    private void ajouterTotaux(Document document, VenteResponse vente) throws DocumentException {
        PdfPTable totaux = new PdfPTable(2);
        totaux.setWidthPercentage(45);
        totaux.setHorizontalAlignment(Element.ALIGN_RIGHT);
        totaux.setWidths(new float[]{1.2f, 1f});
        // Éviter que le bloc des totaux ne soit coupé entre deux pages.
        totaux.setKeepTogether(true);

        ajouterLigneTotal(totaux, "TOTAL", formatMontant(vente.getMontantTotal()), true);
        if (vente.getMontantPaye() != null) {
            ajouterLigneTotal(totaux, "Payé", formatMontant(vente.getMontantPaye()), false);
        }
        if (vente.getResteDu() != null && vente.getResteDu().compareTo(BigDecimal.ZERO) > 0) {
            ajouterLigneTotal(totaux, "Reste dû", formatMontant(vente.getResteDu()), false);
        }
        if (vente.getStatutLibelle() != null) {
            ajouterLigneTotal(totaux, "Statut", vente.getStatutLibelle(), false);
        }

        document.add(totaux);
    }

    private void ajouterPied(Document document) throws DocumentException {
        Paragraph merci = new Paragraph("Merci de votre confiance !", fontGras);
        merci.setAlignment(Element.ALIGN_CENTER);
        merci.setSpacingBefore(18);
        document.add(merci);

        Paragraph mentions = new Paragraph(
                "Facture générée électroniquement, valable sans signature. "
                        + "Montants exprimés en francs CFA (XOF). "
                        + "Les marchandises vendues ne sont ni reprises ni échangées sauf mention contraire.",
                fontPied);
        mentions.setAlignment(Element.ALIGN_CENTER);
        mentions.setSpacingBefore(6);
        document.add(mentions);
    }

    // ---------- Helpers ----------

    /**
     * Octets du logo, lus une seule fois depuis le classpath puis mémorisés.
     * {@code null} tant qu'on n'a pas tenté la lecture ; tableau vide si le logo
     * est absent / illisible (on ne réessaie alors pas à chaque facture).
     */
    private volatile byte[] logoCache;

    private Image chargerLogo() {
        byte[] bytes = logoCache;
        if (bytes == null) {
            bytes = lireLogo();
            logoCache = bytes;
        }
        if (bytes.length == 0) {
            return null;
        }
        try {
            // Une nouvelle Image par document : un objet Image iText ne se partage
            // pas entre documents, mais on réutilise les octets déjà en mémoire.
            return Image.getInstance(bytes);
        } catch (Exception e) {
            log.warn("Logo de facture illisible ({}), en-tête texte utilisé", LOGO_CLASSPATH);
            return null;
        }
    }

    private byte[] lireLogo() {
        try {
            ClassPathResource resource = new ClassPathResource(LOGO_CLASSPATH);
            if (!resource.exists()) {
                return new byte[0];
            }
            try (InputStream in = resource.getInputStream()) {
                return in.readAllBytes();
            }
        } catch (Exception e) {
            log.warn("Logo de facture introuvable ou illisible ({}), en-tête texte utilisé", LOGO_CLASSPATH);
            return new byte[0];
        }
    }

    private String numeroAffiche(VenteResponse vente) {
        if (vente.getNumeroFacture() != null && !vente.getNumeroFacture().isBlank()) {
            return vente.getNumeroFacture();
        }
        // Repli pour les ventes antérieures à la numérotation (issue #6)
        long id = vente.getId() != null ? vente.getId() : 0L;
        return "#" + String.format("%06d", id);
    }

    private String nomArticle(LigneVenteDto ligne) {
        if (ligne.getProduit() != null && ligne.getProduit().getNom() != null) {
            return ligne.getProduit().getNom();
        }
        return "Produit #" + ligne.getProduitId();
    }

    private Paragraph ligneInfo(String libelle, String valeur) {
        Paragraph p = new Paragraph();
        p.add(new Chunk(libelle, fontGras));
        p.add(new Chunk(valeur != null ? valeur : "", fontNormal));
        return p;
    }

    private void ajouterCelluleEntete(PdfPTable table, String texte, int alignement) {
        PdfPCell cell = new PdfPCell(new Phrase(texte, fontEntete));
        cell.setBackgroundColor(BRAND);
        cell.setHorizontalAlignment(alignement);
        cell.setPadding(5);
        table.addCell(cell);
    }

    private void ajouterCellule(PdfPTable table, String texte, int alignement, BaseColor fond) {
        PdfPCell cell = new PdfPCell(new Phrase(texte, fontNormal));
        cell.setHorizontalAlignment(alignement);
        cell.setBackgroundColor(fond);
        cell.setPadding(4);
        table.addCell(cell);
    }

    private void ajouterLigneTotal(PdfPTable table, String libelle, String valeur, boolean fort) {
        Font fLibelle = fort ? fontTotal : fontGras;
        Font fValeur = fort ? fontTotal : fontNormal;

        PdfPCell cLibelle = new PdfPCell(new Phrase(libelle, fLibelle));
        cLibelle.setBorder(fort ? Rectangle.TOP : Rectangle.NO_BORDER);
        cLibelle.setHorizontalAlignment(Element.ALIGN_LEFT);
        cLibelle.setPadding(4);
        table.addCell(cLibelle);

        PdfPCell cValeur = new PdfPCell(new Phrase(valeur, fValeur));
        cValeur.setBorder(fort ? Rectangle.TOP : Rectangle.NO_BORDER);
        cValeur.setHorizontalAlignment(Element.ALIGN_RIGHT);
        cValeur.setPadding(4);
        table.addCell(cValeur);
    }

    private String formatMontant(BigDecimal montant) {
        if (montant == null) {
            return "";
        }
        NumberFormat nf = NumberFormat.getNumberInstance(Locale.FRENCH);
        nf.setGroupingUsed(true);
        nf.setMinimumFractionDigits(0);
        nf.setMaximumFractionDigits(0);
        // Le JDK 21 (CLDR) utilise l'espace fine insécable U+202F comme séparateur
        // de milliers ; ce glyphe est absent de la police Helvetica/WinAnsi d'iText 5
        // et serait silencieusement supprimé ("37500" au lieu de "37 500"). On le
        // normalise (ainsi que l'espace insécable U+00A0) en espace ordinaire.
        String formate = nf.format(montant)
                .replace(' ', ' ')
                .replace(' ', ' ');
        return formate + " FCFA";
    }
}
