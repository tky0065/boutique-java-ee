package com.enokdev.boutique.model;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Versement encaissé pour une {@link Vente} (issue #15 — F8).
 *
 * <p>Une vente peut recevoir plusieurs paiements (partiels) jusqu'à être
 * soldée. La {@code reference} porte la référence de transaction mobile money
 * (saisie manuelle), facultative pour les espèces.</p>
 */
@Entity
@Table(name = "paiements")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Paiement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "vente_id", nullable = false)
    private Vente vente;

    @Column(name = "montant", nullable = false)
    private BigDecimal montant;

    @Column(name = "date_paiement", nullable = false)
    private LocalDateTime datePaiement;

    @Enumerated(EnumType.STRING)
    @Column(name = "moyen_paiement", nullable = false)
    private MoyenPaiement moyenPaiement;

    /** Référence de transaction mobile money (facultative). */
    @Column(name = "reference")
    private String reference;
}
