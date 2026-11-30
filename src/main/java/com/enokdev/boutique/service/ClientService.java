package com.enokdev.boutique.service;

import com.enokdev.boutique.dto.ClientDto;
import com.enokdev.boutique.dto.PageResponse;
import com.enokdev.boutique.mapper.ClientMapper;
import com.enokdev.boutique.model.Client;
import com.enokdev.boutique.model.Vente;
import com.enokdev.boutique.repository.ClientRepository;
import com.enokdev.boutique.repository.VenteRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Gestion de l'annuaire clients et migration du texte libre {@code nomClient}
 * (issue #7 — F7).
 */
@Service
@Transactional
@RequiredArgsConstructor
public class ClientService {

    private final ClientRepository clientRepository;
    private final VenteRepository venteRepository;
    private final ClientMapper clientMapper;
    private final Logger log = LogManager.getLogger();

    // ---------------------------------------------------------------- CRUD

    public ClientDto getClientById(Long id) {
        return clientRepository.findById(id)
                .map(clientMapper::toDto)
                .orElseThrow(() -> new EntityNotFoundException("Client non trouvé avec l'ID : " + id));
    }

    public ClientDto saveClient(ClientDto dto) {
        Client client = clientMapper.toEntity(dto);
        client.setNom(ClientMigration.normaliserNom(client.getNom()));
        return clientMapper.toDto(clientRepository.save(client));
    }

    public void updateClient(Long id, ClientDto dto) {
        Client client = clientRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Client non trouvé avec l'ID : " + id));
        clientMapper.updateEntityFromDto(dto, client);
        client.setNom(ClientMigration.normaliserNom(client.getNom()));
        clientRepository.save(client);
    }

    public void deleteClient(Long id) {
        clientRepository.deleteById(id);
    }

    public PageResponse<ClientDto> getClientsPagines(int page, int size) {
        int startIndex = page * size;
        Long total = clientRepository.getTotalClients();
        List<ClientDto> contenu = clientRepository.findAllWithPagination(startIndex, size).stream()
                .map(clientMapper::toDto)
                .collect(Collectors.toList());
        return new PageResponse<>(contenu, page, size, total);
    }

    public PageResponse<ClientDto> rechercherPagine(String terme, int page, int size) {
        int startIndex = page * size;
        Long total = clientRepository.countRecherche(terme);
        List<ClientDto> contenu = clientRepository.rechercherWithPagination(terme, startIndex, size).stream()
                .map(clientMapper::toDto)
                .collect(Collectors.toList());
        return new PageResponse<>(contenu, page, size, total);
    }

    /**
     * Recherche limitée pour l'autocomplete de la caisse.
     */
    @Transactional(readOnly = true)
    public List<ClientDto> rechercher(String terme, int maxResults) {
        if (terme == null || terme.trim().isEmpty()) {
            return List.of();
        }
        return clientRepository.rechercher(terme.trim(), maxResults).stream()
                .map(clientMapper::toDto)
                .collect(Collectors.toList());
    }

    // ----------------------------------------------------------- Migration

    /**
     * Migre le texte libre {@code Vente.nomClient} vers des entités {@link Client}.
     *
     * <p>Idempotente et réversible : ne traite que les ventes sans client
     * rattaché, réutilise une fiche existante de même nom (casse/espaces
     * ignorés) sinon en crée une, puis relie la vente. Ne touche jamais au
     * texte {@code nomClient} (préservé). Une 2ᵉ exécution ne fait rien.</p>
     *
     * @return le nombre de ventes nouvellement rattachées.
     */
    public int migrerNomClientsVersClients() {
        List<Vente> ventes = venteRepository.findSansClientAvecNomClient();
        if (ventes.isEmpty()) {
            return 0;
        }
        log.info("Migration nomClient -> Client : {} vente(s) à traiter", ventes.size());

        // Cache des clients déjà connus/créés pendant cette passe (clé normalisée).
        Map<String, Client> cache = new HashMap<>();
        int rattachees = 0;

        for (Vente vente : ventes) {
            String cle = ClientMigration.cleNormalisee(vente.getNomClient());
            if (cle == null) {
                continue;
            }
            Client client = cache.computeIfAbsent(cle, k ->
                    clientRepository.findFirstByNomNormalise(ClientMigration.normaliserNom(vente.getNomClient()))
                            .orElseGet(() -> clientRepository.save(
                                    Client.builder()
                                            .nom(ClientMigration.normaliserNom(vente.getNomClient()))
                                            .build())));
            vente.setClient(client);
            venteRepository.save(vente);
            rattachees++;
        }
        log.info("Migration nomClient -> Client terminée : {} vente(s) rattachée(s)", rattachees);
        return rattachees;
    }
}
