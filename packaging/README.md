# Packaging — Installeur Windows autonome

Ce dossier contient de quoi produire un **ZIP d'installation Windows
autonome** de l'application Boutique (issue
[#9](https://github.com/tky0065/boutique-java-ee/issues/9)) : application
(WAR) + **Apache Tomcat 11 embarqué** + **JRE Temurin 21 embarqué**. Aucun
pré-requis sur le poste cible (ni Java, ni Tomcat, ni base, ni Internet).

## Construire l'installeur

```bash
./mvnw -Pwindows-dist -DskipTests verify
```

Résultat : `target/dist/Boutique-Setup-Windows-<version>.zip`.

Le profil `windows-dist` (défini dans `pom.xml`, **inactif par défaut**) :

1. télécharge, avec **cache** et **vérification d'empreinte** (SHA-256/512),
   Apache Tomcat 11.0.29 et le JRE Temurin 21 Windows x64
   (`download-maven-plugin`) — aucun binaire n'est committé dans Git ;
2. assemble la disposition installée (`maven-antrun-plugin`) :
   `jre/`, `tomcat/` (avec l'application en `webapps/ROOT.war`), les scripts ;
3. produit `boutique-app.zip` (payload) puis l'installeur final contenant
   `install.bat`, `boutique-app.zip` et `README.txt`.

`./mvnw package` (sans le profil) reste rapide et hors-ligne : il ne
télécharge rien et ne produit que le WAR.

## Scripts (`packaging/windows/`)

| Fichier | Rôle |
|---|---|
| `install.bat` | Installe dans `C:\Boutique` (élévation UAC, décompression, raccourcis Bureau + Menu Démarrer, option « démarrer avec Windows » via `/startup`). |
| `Boutique.vbs` | Lanceur silencieux (démarre le serveur sans fenêtre console). |
| `start-boutique.bat` | Positionne l'environnement (JRE/Tomcat, `BOUTIQUE_DB_URL`), démarre Tomcat, attend le port 8080, ouvre le navigateur. |
| `stop-boutique.bat` | Arrêt propre du serveur. |
| `uninstall.bat` | Arrêt + suppression des raccourcis et de `C:\Boutique`. |
| `README.txt` | Mode d'emploi utilisateur final + procédure de test d'acceptation Windows. |

## Test d'acceptation (manuel, Windows)

L'exécution réelle de `install.bat` et des raccourcis nécessite un poste
**Windows 10/11 x64** et ne peut pas être automatisée hors Windows. La
procédure pas-à-pas est décrite dans `packaging/windows/README.txt`
(section « TEST D'ACCEPTATION MANUEL »).

La conception et les éléments vérifiables hors Windows (assemblage du ZIP
par le build, démarrage réel de l'application sur Tomcat 11 + Java 21 avec
base H2) sont décrits dans
`docs/superpowers/specs/2026-11-30-install-zip-windows-design.md`.
