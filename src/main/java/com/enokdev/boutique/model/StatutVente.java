package com.enokdev.boutique.model;

/**
 * Statut de règlement d'une {@link Vente} (issue #15 — F8).
 *
 * <ul>
 *   <li>{@link #PAYEE} : entièrement réglée (reste dû nul).</li>
 *   <li>{@link #PARTIELLE} : un ou plusieurs versements, mais reste un dû.</li>
 *   <li>{@link #CREDIT} : aucun versement (totalement à crédit).</li>
 * </ul>
 */
public enum StatutVente {
    PAYEE("Payée"),
    PARTIELLE("Partielle"),
    CREDIT("Crédit");

    private final String libelle;

    StatutVente(String libelle) {
        this.libelle = libelle;
    }

    public String getLibelle() {
        return libelle;
    }
}
