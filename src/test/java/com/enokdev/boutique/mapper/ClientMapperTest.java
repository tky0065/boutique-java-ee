package com.enokdev.boutique.mapper;

import com.enokdev.boutique.dto.ClientDto;
import com.enokdev.boutique.model.Client;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * Round-trip entité/DTO du client (issue #7 — F7).
 */
class ClientMapperTest {

    private final ClientMapper mapper = new ClientMapper();

    private Client client() {
        return Client.builder()
                .id(3L)
                .nom("Awa Diop")
                .telephone("771234567")
                .quartier("Médina")
                .ville("Dakar")
                .build();
    }

    @Test
    void toDto_puis_toEntity_preserveTousLesChamps() {
        ClientDto dto = mapper.toDto(client());
        assertEquals(3L, dto.getId());
        assertEquals("Awa Diop", dto.getNom());
        assertEquals("771234567", dto.getTelephone());
        assertEquals("Médina", dto.getQuartier());
        assertEquals("Dakar", dto.getVille());

        Client back = mapper.toEntity(dto);
        assertEquals(3L, back.getId());
        assertEquals("Awa Diop", back.getNom());
        assertEquals("771234567", back.getTelephone());
        assertEquals("Médina", back.getQuartier());
        assertEquals("Dakar", back.getVille());
    }

    @Test
    void updateEntityFromDto_metAJourLesChamps() {
        Client existant = client();
        ClientDto dto = ClientDto.builder()
                .id(3L)
                .nom("Awa Ndiaye")
                .telephone("770000000")
                .quartier("Plateau")
                .ville("Dakar")
                .build();

        mapper.updateEntityFromDto(dto, existant);

        assertEquals("Awa Ndiaye", existant.getNom());
        assertEquals("770000000", existant.getTelephone());
        assertEquals("Plateau", existant.getQuartier());
    }

    @Test
    void toDto_null_renvoieNull() {
        assertNull(mapper.toDto(null));
        assertNull(mapper.toEntity(null));
    }
}
