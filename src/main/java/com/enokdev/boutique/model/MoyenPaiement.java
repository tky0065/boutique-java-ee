package com.enokdev.boutique.model;

/**
 * Moyen de paiement d'un {@link Paiement} (issue #15 — F8).
 *
 * <p>Espèces + mobile money courants au Burkina Faso. La référence de
 * transaction (mobile money) est saisie manuellement sur le {@link Paiement}.</p>
 */
public enum MoyenPaiement {
    ESPECES("Espèces"),
    ORANGE_MONEY("Orange Money"),
    MOOV_MONEY("Moov Money"),
    WAVE("Wave"),
    SANK("Sank Money");

    private final String libelle;

    MoyenPaiement(String libelle) {
        this.libelle = libelle;
    }

    public String getLibelle() {
        return libelle;
    }
}
