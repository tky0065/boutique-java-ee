package com.enokdev.boutique.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO du {@link com.enokdev.boutique.model.Client} (issue #7 — F7).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ClientDto {

    private Long id;

    @NotBlank(message = "Le nom du client est obligatoire")
    @Size(min = 2, max = 100, message = "Le nom doit contenir entre 2 et 100 caractères")
    private String nom;

    @Size(max = 30, message = "Le téléphone ne doit pas dépasser 30 caractères")
    private String telephone;

    @Size(max = 100, message = "Le quartier ne doit pas dépasser 100 caractères")
    private String quartier;

    @Size(max = 100, message = "La ville ne doit pas dépasser 100 caractères")
    private String ville;
}
