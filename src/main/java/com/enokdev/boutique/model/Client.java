package com.enokdev.boutique.model;

import jakarta.persistence.*;
import lombok.*;

/**
 * Client de la boutique (annuaire). Issue #7 — F7.
 *
 * <p>Remplace le texte libre {@code Vente.nomClient} par une vraie entité
 * référençable, base de l'affichage des créances par client (F8).</p>
 *
 * <p>Seul {@code nom} est obligatoire : un client de passage peut être créé
 * rapidement depuis la caisse avec un simple nom. Le téléphone et la
 * localisation (quartier / ville) sont facultatifs.</p>
 */
@Entity
@Table(name = "clients")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Client {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String nom;

    @Column
    private String telephone;

    @Column
    private String quartier;

    @Column
    private String ville;
}
