package com.enokdev.boutique.service;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * Construction du lien de partage WhatsApp d'une facture (issue #14 — F6).
 *
 * <p>Produit un lien {@code https://wa.me/...?text=...} pré-rempli que la vue
 * ouvre dans un nouvel onglet. <b>Rien n'est envoyé depuis le serveur.</b></p>
 *
 * <p>Le message est un récapitulatif autonome de la facture (boutique, numéro,
 * total, statut). Il n'inclut volontairement <b>pas</b> de lien de
 * téléchargement : l'endpoint PDF est protégé par la session du vendeur et un
 * tel lien serait inutilisable par le client. Le PDF se partage en le
 * téléchargeant puis en le joignant via le partage natif de WhatsApp.</p>
 *
 * <p>Le numéro n'est pré-rempli que s'il est au format international non
 * ambigu ({@code +...} ou {@code 00...}) : {@code wa.me} exige l'indicatif pays
 * et deviner celui d'un numéro local donnerait un destinataire erroné. Sinon le
 * lien ouvre WhatsApp sans destinataire (l'utilisateur choisit le contact).</p>
 */
public final class FacturePartage {

    private FacturePartage() {
    }

    /**
     * @param nomBoutique nom de la boutique (en-tête du message)
     * @param numeroFacture numéro FAC-AAAA-NNNNN, ou autre repère déjà formaté
     * @param totalFormate montant total déjà formaté (ex. « 37 500 FCFA »)
     * @param statutLibelle statut de règlement affichable, ou {@code null}
     * @param telephone téléphone du client (brut), ou {@code null}
     * @return lien {@code wa.me} prêt à ouvrir
     */
    public static String lienWhatsapp(String nomBoutique, String numeroFacture,
                                      String totalFormate, String statutLibelle, String telephone) {
        StringBuilder message = new StringBuilder();
        message.append("Bonjour, voici votre facture ")
                .append(numeroFacture != null ? numeroFacture : "")
                .append(" d'un montant de ")
                .append(totalFormate != null ? totalFormate : "");
        if (statutLibelle != null && !statutLibelle.isBlank()) {
            message.append(" (").append(statutLibelle).append(')');
        }
        message.append(". Merci de votre confiance");
        if (nomBoutique != null && !nomBoutique.isBlank()) {
            message.append(" — ").append(nomBoutique);
        }
        message.append(" !");

        String texte = URLEncoder.encode(message.toString(), StandardCharsets.UTF_8);
        return "https://wa.me/" + numeroInternational(telephone) + "?text=" + texte;
    }

    /**
     * Normalise un téléphone en chiffres d'un numéro international, ou renvoie
     * une chaîne vide si le format est ambigu (numéro local sans indicatif).
     */
    static String numeroInternational(String telephone) {
        if (telephone == null) {
            return "";
        }
        String trim = telephone.trim();
        String digits = trim.replaceAll("[^0-9]", "");
        if (digits.isEmpty()) {
            return "";
        }
        if (trim.startsWith("+")) {
            return digits;
        }
        if (digits.startsWith("00")) {
            return digits.substring(2);
        }
        // Numéro local ambigu : on ne devine pas l'indicatif pays.
        return "";
    }
}
