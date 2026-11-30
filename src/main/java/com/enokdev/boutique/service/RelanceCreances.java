package com.enokdev.boutique.service;

import com.enokdev.boutique.dto.CreanceClientDto;

import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Logique pure des relances de créances (issue #20 — F9).
 *
 * <p>Tri (montant / ancienneté), filtre texte, calcul d'ancienneté et
 * préparation du message et du lien WhatsApp de relance. Sans accès base
 * (comme {@link PaiementCalculator}) afin d'être testable unitairement.
 * Argent en {@link BigDecimal}, XOF sans décimale ; montant {@code null}
 * traité comme zéro.</p>
 */
public final class RelanceCreances {

    /** Critère de tri par ancienneté (créance la plus ancienne d'abord). */
    public static final String TRI_ANCIENNETE = "anciennete";
    /** Critère de tri par montant décroissant (défaut). */
    public static final String TRI_MONTANT = "montant";

    private static final Locale FR = Locale.forLanguageTag("fr-FR");

    private RelanceCreances() {
    }

    /**
     * Normalise le critère de tri reçu en entrée vers l'une des valeurs connues
     * ({@link #TRI_ANCIENNETE} ou {@link #TRI_MONTANT}). Toute valeur inconnue
     * ou absente retombe sur {@link #TRI_MONTANT} (défaut), ce qui garantit un
     * en-tête de colonne cohérent avec le tri réellement appliqué.
     */
    public static String normaliserTri(String critere) {
        return TRI_ANCIENNETE.equalsIgnoreCase(critere) ? TRI_ANCIENNETE : TRI_MONTANT;
    }

    private static BigDecimal nz(BigDecimal value) {
        return value != null ? value : BigDecimal.ZERO;
    }

    /**
     * Ancienneté en jours d'une créance = nombre de jours entre la vente non
     * soldée la plus ancienne et aujourd'hui. {@code null} → 0 ; jamais négatif
     * (une date future est ramenée à 0).
     */
    public static int ancienneteJours(LocalDateTime plusAncienne, LocalDate aujourdhui) {
        if (plusAncienne == null || aujourdhui == null) {
            return 0;
        }
        long jours = ChronoUnit.DAYS.between(plusAncienne.toLocalDate(), aujourdhui);
        return jours < 0 ? 0 : (int) jours;
    }

    /**
     * Copie triée de la liste. {@code "anciennete"} : plus ancien d'abord
     * (ancienneté décroissante), départage par montant décroissant ; sinon
     * (défaut {@code "montant"}) : montant décroissant. Null-safe.
     */
    public static List<CreanceClientDto> trier(List<CreanceClientDto> creances, String critere) {
        if (creances == null) {
            return List.of();
        }
        Comparator<CreanceClientDto> parMontant =
                Comparator.comparing(c -> nz(c.getTotalCreance()));
        Comparator<CreanceClientDto> comparateur;
        if (TRI_ANCIENNETE.equalsIgnoreCase(critere)) {
            comparateur = Comparator
                    .comparingInt((CreanceClientDto c) ->
                            c.getAncienneteJours() != null ? c.getAncienneteJours() : 0)
                    .reversed()
                    .thenComparing(parMontant.reversed());
        } else {
            comparateur = parMontant.reversed();
        }
        return creances.stream().sorted(comparateur).toList();
    }

    /**
     * Filtre insensible à la casse sur le nom et le téléphone du client.
     * {@code q} vide/null → liste inchangée. Null-safe.
     */
    public static List<CreanceClientDto> filtrer(List<CreanceClientDto> creances, String q) {
        if (creances == null) {
            return List.of();
        }
        if (q == null || q.isBlank()) {
            return List.copyOf(creances);
        }
        String recherche = q.trim().toLowerCase(FR);
        String rechercheChiffres = chiffresUniquement(q);
        return creances.stream()
                .filter(c -> contient(c.getClientNom(), recherche)
                        || contient(c.getClientTelephone(), recherche)
                        || telephoneCorrespond(c.getClientTelephone(), rechercheChiffres))
                .toList();
    }

    private static boolean contient(String valeur, String recherche) {
        return valeur != null && valeur.toLowerCase(FR).contains(recherche);
    }

    /**
     * Correspondance téléphone sur les chiffres seuls : « 77 000 » retrouve
     * « 77000 » malgré les espaces de saisie. Ignoré si la recherche ne contient
     * aucun chiffre.
     */
    private static boolean telephoneCorrespond(String telephone, String rechercheChiffres) {
        return !rechercheChiffres.isEmpty()
                && chiffresUniquement(telephone).contains(rechercheChiffres);
    }

    /**
     * Montant formaté en XOF sans décimale, groupé par une espace ASCII simple
     * (ex. {@code 12 500}). Le séparateur est forcé à une espace ordinaire — et
     * non l'espace insécable étroite (U+202F) de la locale fr-FR — afin que le
     * rendu soit identique partout, notamment dans le PDF iText dont la police
     * Helvetica (Cp1252) ne sait pas afficher U+202F.
     */
    public static String montantFcfa(BigDecimal montant) {
        DecimalFormatSymbols symboles = new DecimalFormatSymbols(FR);
        symboles.setGroupingSeparator(' ');
        DecimalFormat f = new DecimalFormat("#,##0", symboles);
        return f.format(nz(montant));
    }

    /**
     * Message de relance courtois en français, avec le nom du client et le
     * reste dû. Prêt à être envoyé par WhatsApp/SMS (aucun envoi automatique).
     */
    public static String messageRelance(CreanceClientDto creance) {
        String nom = creance != null && creance.getClientNom() != null
                ? creance.getClientNom() : "";
        BigDecimal montant = creance != null ? creance.getTotalCreance() : BigDecimal.ZERO;
        return "Bonjour " + nom + ", nous vous rappelons que votre solde dû est de "
                + montantFcfa(montant) + " FCFA. Merci de régulariser votre situation. Cordialement.";
    }

    /**
     * Lien WhatsApp {@code https://wa.me/<chiffres>?text=<message encodé>}.
     * Le numéro est normalisé (chiffres uniquement). {@code null} si le
     * téléphone est vide ou ne contient aucun chiffre.
     */
    public static String lienWhatsApp(String telephone, String message) {
        String chiffres = chiffresUniquement(telephone);
        if (chiffres.isEmpty()) {
            return null;
        }
        // URLEncoder encode l'espace en '+' ; wa.me l'accepte mais %20 est la
        // forme la plus sûre dans une query.
        String texte = URLEncoder.encode(message != null ? message : "", StandardCharsets.UTF_8)
                .replace("+", "%20");
        return "https://wa.me/" + chiffres + "?text=" + texte;
    }

    private static String chiffresUniquement(String telephone) {
        if (telephone == null) {
            return "";
        }
        return telephone.replaceAll("\\D", "");
    }
}
