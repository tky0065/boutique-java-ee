package com.enokdev.boutique.model;

import jakarta.persistence.*;
import lombok.*;

/**
 * Registre interne des lignes semées par le jeu de données de démonstration
 * (issue #19 — F14).
 *
 * <p>Chaque ligne de démo (produit, client, vente, livraison, utilisateur) est
 * référencée ici par {@code (typeEntite, referenceId)}. Ce registre garantit un
 * effacement <strong>chirurgical</strong> : seules les lignes réellement semées
 * sont supprimées, jamais les vraies données saisies par l'utilisateur. Il sert
 * aussi de garde-fou d'idempotence : s'il est non vide, la démo est déjà
 * chargée.</p>
 */
@Entity
@Table(name = "demo_data_marker")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DemoDataMarker {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Type de l'entité référencée (cf. {@link TypeEntite}). */
    @Enumerated(EnumType.STRING)
    @Column(name = "type_entite", nullable = false)
    private TypeEntite typeEntite;

    /** Identifiant de la ligne semée dans sa table d'origine. */
    @Column(name = "reference_id", nullable = false)
    private Long referenceId;

    /** Types d'entités traçables comme données de démonstration. */
    public enum TypeEntite {
        UTILISATEUR,
        PRODUIT,
        CLIENT,
        LIVRAISON,
        VENTE
    }
}