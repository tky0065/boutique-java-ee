package com.enokdev.boutique.mapper;

import com.enokdev.boutique.dto.ClientDto;
import com.enokdev.boutique.model.Client;
import org.springframework.stereotype.Service;

/**
 * Conversions {@link Client} &lt;-&gt; {@link ClientDto} (issue #7 — F7).
 */
@Service
public class ClientMapper {

    public ClientDto toDto(Client client) {
        if (client == null) return null;
        return ClientDto.builder()
                .id(client.getId())
                .nom(client.getNom())
                .telephone(client.getTelephone())
                .quartier(client.getQuartier())
                .ville(client.getVille())
                .build();
    }

    public Client toEntity(ClientDto dto) {
        if (dto == null) return null;
        return Client.builder()
                .id(dto.getId())
                .nom(dto.getNom())
                .telephone(dto.getTelephone())
                .quartier(dto.getQuartier())
                .ville(dto.getVille())
                .build();
    }

    public void updateEntityFromDto(ClientDto dto, Client client) {
        if (dto == null || client == null) return;
        client.setNom(dto.getNom());
        client.setTelephone(dto.getTelephone());
        client.setQuartier(dto.getQuartier());
        client.setVille(dto.getVille());
    }
}
