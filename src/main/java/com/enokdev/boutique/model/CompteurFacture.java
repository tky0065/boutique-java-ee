package com.enokdev.boutique.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Compteur de factures par année (issue #6 — F4).
 *
 * <p>Une ligne par année civile ; {@link #dernierNumero} est le dernier numéro
 * de séquence attribué pour cette année. L'incrément ({@link #prochainNumero()})
 * est appliqué dans la transaction de validation de la vente, sous verrou
 * pessimiste côté dépôt, ce qui garantit une séquence <em>continue et sans
 * trou</em>, remise à zéro à chaque changement d'année (nouvelle ligne).</p>
 *
 * <p>Ce compteur est volontairement indépendant de l'identifiant technique des
 * ventes : supprimer une vente ne crée pas de « trou » dans la logique
 * d'attribution, et aucun numéro n'est pré-réservé avant la validation.</p>
 */
@Entity
@Table(name = "compteur_facture")
@Getter
@Setter
@NoArgsConstructor
public class CompteurFacture {

    /** Année civile (ex. 2026) servant de clé : une séquence par année. */
    @Id
    @Column(name = "annee", nullable = false, updatable = false)
    private int annee;

    /** Dernier numéro de séquence attribué pour l'année (0 = aucun). */
    @Column(name = "dernier_numero", nullable = false)
    private long dernierNumero;

    public CompteurFacture(int annee) {
        this.annee = annee;
        this.dernierNumero = 0L;
    }

    /**
     * Incrémente le compteur et renvoie le numéro de séquence fraîchement
     * attribué (le premier de l'année vaut 1). Appelé une seule fois par
     * facture validée, dans une transaction sérialisée par verrou.
     */
    public long prochainNumero() {
        return ++dernierNumero;
    }
}
