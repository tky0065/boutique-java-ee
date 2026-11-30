package com.enokdev.boutique.backup;

import java.time.Instant;
import java.time.LocalDate;

/**
 * Description d'une sauvegarde présente sur le disque.
 *
 * @param fileName   nom du fichier (ex. {@code boutique-20260615-000000.mv.db})
 * @param createdAt  instant encodé dans le nom du fichier
 * @param sizeBytes  taille du fichier en octets
 * @param date       jour de la sauvegarde (dérivé du nom)
 */
public record BackupInfo(String fileName, Instant createdAt, long sizeBytes, LocalDate date) {
}
