package com.enokdev.boutique.config;

import com.enokdev.boutique.backup.ConnectivityCheck;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.PropertySource;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Active la planification Spring (pour la sauvegarde de minuit) et charge la
 * configuration de sauvegarde. {@code database.properties} est rechargé ici
 * pour garantir que {@code db.url} est résoluble dans le contexte où vit
 * {@code BackupService}, indépendamment de l'ordre de scan.
 */
@Configuration
@EnableScheduling
@PropertySource({"classpath:database.properties", "classpath:backup.properties"})
public class BackupConfig {

    /** Sonde de connectivité par défaut pour la copie cloud optionnelle. */
    @Bean
    public ConnectivityCheck connectivityCheck() {
        return ConnectivityCheck.tcpProbe();
    }
}
