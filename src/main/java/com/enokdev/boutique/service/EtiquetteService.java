package com.enokdev.boutique.service;

import com.enokdev.boutique.dto.ProduitDto;
import com.enokdev.boutique.utils.StringUtils;
import com.itextpdf.text.Document;
import com.itextpdf.text.DocumentException;
import com.itextpdf.text.Element;
import com.itextpdf.text.Font;
import com.itextpdf.text.FontFactory;
import com.itextpdf.text.Image;
import com.itextpdf.text.PageSize;
import com.itextpdf.text.Paragraph;
import com.itextpdf.text.Rectangle;
import com.itextpdf.text.pdf.Barcode128;
import com.itextpdf.text.pdf.PdfContentByte;
import com.itextpdf.text.pdf.PdfPCell;
import com.itextpdf.text.pdf.PdfPTable;
import com.itextpdf.text.pdf.PdfWriter;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.List;
import java.util.Locale;

/**
 * Génération des étiquettes code-barres / prix imprimables (issue #5 — F3).
 *
 * <p>Symbologie : <b>Code 128</b> (iText {@link Barcode128}). Choisie car elle encode
 * n'importe quelle valeur alphanumérique de longueur variable sans contrainte de
 * chiffre de contrôle (contrairement à l'EAN-13), ce qui permet d'encoder directement
 * l'identifiant du produit.</p>
 *
 * <p>La valeur encodée est l'<b>identifiant du produit</b> : scanné, il est saisi tel
 * quel dans le champ de recherche (prépare l'issue F5). Aucun nouveau champ en base
 * n'est nécessaire, le code-barres est dérivé de l'id existant.</p>
 */
@Service
public class EtiquetteService {

    /** Nombre d'étiquettes par ligne sur la page A4. */
    private static final int COLONNES = 3;
    /**
     * Hauteur minimale d'une cellule d'étiquette (points). On utilise une hauteur
     * <em>minimale</em> et non fixe : une cellule à hauteur fixe tronque le contenu
     * qui dépasse (iText rognerait le code-barres et le prix), alors qu'une hauteur
     * minimale garantit une taille homogène tout en laissant la place à un nom long.
     */
    private static final float HAUTEUR_ETIQUETTE = 100f;
    /** Bornes de quantité acceptées par étiquette (protège contre les PDF démesurés). */
    public static final int QUANTITE_MIN = 1;
    public static final int QUANTITE_MAX = 100;
    /** Plafond global d'étiquettes par PDF (protège contre un document démesuré). */
    public static final int TOTAL_MAX = 2000;

    /**
     * Une ligne de commande d'étiquettes : un produit et le nombre d'exemplaires voulus.
     */
    public record LigneEtiquette(ProduitDto produit, int quantite) {
        public LigneEtiquette {
            if (produit == null) {
                throw new IllegalArgumentException("Le produit est obligatoire");
            }
            if (quantite < QUANTITE_MIN) {
                quantite = QUANTITE_MIN;
            }
            if (quantite > QUANTITE_MAX) {
                quantite = QUANTITE_MAX;
            }
        }
    }

    /**
     * Valeur encodée dans le code-barres d'un produit : son identifiant, sous forme
     * de chaîne. Scanné, il est recherché tel quel (issue F5).
     */
    public String codeBarre(ProduitDto produit) {
        if (produit == null || produit.getId() == null) {
            throw new IllegalArgumentException("Le produit et son identifiant sont obligatoires");
        }
        return String.valueOf(produit.getId());
    }

    /**
     * Génère un PDF A4 d'étiquettes (plusieurs par page), chacune composée du
     * nom du produit, de son code-barres Code 128 et de son prix en FCFA.
     *
     * @param lignes produits à étiqueter avec leur quantité d'exemplaires
     * @return les octets du PDF généré
     */
    public byte[] genererEtiquettesPdf(List<LigneEtiquette> lignes) {
        if (lignes == null || lignes.isEmpty()) {
            throw new IllegalArgumentException("Aucun produit sélectionné pour les étiquettes");
        }

        Document document = new Document(PageSize.A4, 24f, 24f, 24f, 24f);
        ByteArrayOutputStream baos = new ByteArrayOutputStream();

        try {
            PdfWriter writer = PdfWriter.getInstance(document, baos);
            document.open();
            PdfContentByte cb = writer.getDirectContent();

            PdfPTable table = new PdfPTable(COLONNES);
            table.setWidthPercentage(100);

            int cellulesAjoutees = 0;
            for (LigneEtiquette ligne : lignes) {
                for (int i = 0; i < ligne.quantite() && cellulesAjoutees < TOTAL_MAX; i++) {
                    table.addCell(creerCelluleEtiquette(ligne.produit(), cb));
                    cellulesAjoutees++;
                }
            }

            // Compléter la dernière ligne avec des cellules vides pour garder la grille alignée.
            int reste = cellulesAjoutees % COLONNES;
            if (reste != 0) {
                for (int i = reste; i < COLONNES; i++) {
                    PdfPCell vide = new PdfPCell();
                    vide.setBorder(Rectangle.NO_BORDER);
                    vide.setMinimumHeight(HAUTEUR_ETIQUETTE);
                    table.addCell(vide);
                }
            }

            document.add(table);
        } catch (DocumentException e) {
            throw new RuntimeException("Erreur lors de la génération des étiquettes PDF", e);
        } finally {
            document.close();
        }

        return baos.toByteArray();
    }

    private PdfPCell creerCelluleEtiquette(ProduitDto produit, PdfContentByte cb) {
        Font nomFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9);
        Font prixFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11);

        PdfPCell cell = new PdfPCell();
        cell.setBorder(Rectangle.BOX);
        cell.setPadding(6f);
        cell.setMinimumHeight(HAUTEUR_ETIQUETTE);
        cell.setHorizontalAlignment(Element.ALIGN_CENTER);
        cell.setVerticalAlignment(Element.ALIGN_MIDDLE);

        Paragraph nom = new Paragraph(StringUtils.truncate(produit.getNom(), 24), nomFont);
        nom.setAlignment(Element.ALIGN_CENTER);
        cell.addElement(nom);

        Barcode128 code = new Barcode128();
        code.setCodeType(Barcode128.CODE128);
        code.setCode(codeBarre(produit));
        code.setBarHeight(30f);
        code.setX(0.9f);
        code.setSize(7f);
        code.setBaseline(8f);
        Image image = code.createImageWithBarcode(cb, null, null);
        image.setAlignment(Image.ALIGN_CENTER);
        cell.addElement(image);

        Paragraph prix = new Paragraph(formaterPrix(produit.getPrixUnitaire()) + " FCFA", prixFont);
        prix.setAlignment(Element.ALIGN_CENTER);
        cell.addElement(prix);

        return cell;
    }

    /** Montant en FCFA (XOF), sans décimale, séparateur de milliers par espace. */
    private String formaterPrix(BigDecimal prix) {
        if (prix == null) {
            return "0";
        }
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.FRANCE);
        // Espace insécable : évite une coupure du montant sur deux lignes dans la cellule.
        symbols.setGroupingSeparator(' ');
        DecimalFormat format = new DecimalFormat("#,##0", symbols);
        return format.format(prix);
    }
}
