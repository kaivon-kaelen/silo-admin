# Silo Admin (Android)

Application Android native pour administrer un serveur **Silo** depuis un téléphone ou une tablette. Elle utilise l'API d'administration Silo v2 et inclut la console web Silo complète pour les pages avancées.

## Fonctionnalités

### Écrans natifs

- **Connexion** : adresse du serveur, compte administrateur, code PIN du profil principal si nécessaire. Les jetons restent sur l'appareil (refresh token automatique).
- **Tableau de bord** : état du serveur, statistiques (titres, comptes, flux actifs, stockage), graphique d'activité des flux (24 h / 7 j / 30 j), lectures en direct, top titres et profils, téléchargements, aperçu des bibliothèques, scan global.
- **Sessions & appareils** : lectures en cours, arrêt d'une session avec motif, liste des appareils et profils associés.
- **Utilisateurs** : recherche, création de compte (rôle, téléchargements, demandes, profil principal), détail du compte, modification des limites et de la politique, activation/désactivation, réinitialisation du mot de passe (lien), suppression.
- **Bibliothèques** : liste, création (films, séries, mixte, livres audio, ebooks, podcasts, mangas), modification (nom, dossiers, surveillance en temps réel), scan individuel, scan global, actualisation des métadonnées, suppression.
- **Demandes de médias** : compteurs, filtres (à traiter, en cours, échecs, terminées, toutes), approbation, refus avec motif, annulation, nouvelle tentative.
- **Signalements** : compteurs, filtres (ouverts, résolus, rejetés, tous), résolution et rejet avec note, réponse, réouverture, suppression.
- **Tâches** : tâches planifiées et manuelles groupées par catégorie, état, progression, lancement immédiat.
- **Sauvegardes** : état, destination, rétention, avertissements, lancement manuel, historique, suppression. La restauration s'effectue depuis la console Silo (lien direct).
- **Journaux** : journal applicatif avec recherche, filtre de niveau et copie du texte ; journal d'audit (méthode, statut, chemin, durée).
- **Clés API** : liste, création avec portées, affichage unique de la clé complète, copie, révocation.
- **Réglages** : tous les réglages effectifs du serveur, recherche, modification avec gestion des conflits (ETag), secrets masqués, réglages verrouillés par variables d'environnement, alerte de redémarrage requis.

### Console Silo complète

Le menu latéral contient un accès direct à toutes les pages `/admin/...` du dashboard Silo (Insights, Collections, Sections d'accueil, Sous-titres, Analyse automatique, Découverte des demandes, Groupes d'accès, Appareils, Historique, Import d'historique, Marqueurs, Nœuds, Téléchargements, TV en direct et ses sources, Maintenance, Politique d'accès, Plugins, Recommandations, restauration des sauvegardes, réglages avancés...).

La console s'ouvre dans une WebView déjà connectée : l'application injecte le refresh token et le profil actif dans l'origine du serveur, puis charge la page demandée. Le bouton **globe** de chaque écran ouvre la page correspondante.

## Installation

### APK depuis les workflows

- **Build APK** (`.github/workflows/build.yml`) : se déclenche à chaque `push`, à chaque `pull_request` et manuellement. Il lance les tests, construit un APK release signé avec la même clé que les releases et le publie en artefact `silo-admin-apk` (onglet Actions du dépôt). GitHub range toujours les artefacts Actions dans un zip. Pour télécharger l'APK directement, sans zip, chaque build sur `main` met aussi à jour la release **Dernier build (main)** : https://github.com/kaivon-kaelen/silo-admin/releases/download/latest-build/silo-admin.apk. Comme la clé de signature ne change pas, chaque nouvel APK s'installe par-dessus le précédent.

> Si une ancienne version **debug** (`silo-admin-debug.apk`) est déjà installée, désinstallez-la une fois. L'APK signé a l'identifiant `org.siloserver.admin` et ne peut pas remplacer l'application debug (`org.siloserver.admin.debug`).
- **Release APK** (`.github/workflows/release.yml`) : se déclenche uniquement manuellement depuis l'onglet Actions (**Release APK → Run workflow**). Saisissez la version (format SemVer sans `v`, par exemple `1.2.0`) et choisissez éventuellement une préversion. Le workflow construit l'APK release signé, crée le tag `v<version>` et publie la release GitHub avec l'APK en pièce jointe.

### Signature de la release (facultatif mais recommandé)

Ajoutez ces secrets dans **Settings → Secrets and variables → Actions** :

| Secret | Rôle |
| --- | --- |
| `ANDROID_KEYSTORE_BASE64` | Keystore `.jks` encodé en base64 (`base64 -w0 release.jks`) |
| `ANDROID_KEYSTORE_PASSWORD` | Mot de passe du keystore |
| `ANDROID_KEY_ALIAS` | Alias de la clé |
| `ANDROID_KEY_PASSWORD` | Mot de passe de la clé |

Sans keystore, la release est signée avec la clé debug du runner : elle s'installe, mais les mises à jour suivantes échouent avec un conflit de signature (la clé debug change à chaque build). Configurez les secrets pour des APK mis à jour normalement.

> Si une ancienne version **debug** (`org.siloserver.admin.debug`, artefact `silo-admin-debug.apk`) est déjà installée, désinstallez-la une fois. L'APK signé a l'identifiant `org.siloserver.admin` et ne peut pas remplacer l'application debug.

### Build local

Prérequis : JDK 17, Android SDK (plateforme 35, build-tools 35.0.0), Gradle wrapper fourni.

```bash
export JAVA_HOME=/chemin/vers/jdk-17
export ANDROID_HOME=/chemin/vers/android-sdk
./gradlew testDebugUnitTest
./gradlew assembleDebug
# APK : app/build/outputs/apk/debug/app-debug.apk
```

Build release local :

```bash
./gradlew assembleRelease -PversionName=1.2.0 -PversionCode=12
```

## Notes techniques

- Kotlin, Jetpack Compose (Material 3), Navigation Compose, OkHttp, kotlinx.serialization, Coil.
- `minSdk 26`, `targetSdk 35`, package `org.siloserver.admin`.
- Le trafic HTTP en clair est autorisé car les serveurs Silo sont souvent sur un réseau local (`usesCleartextTraffic=true`). Préférez HTTPS si le serveur est exposé.
- Les jetons de session sont stockés dans les préférences privées de l'application.
- L'API Silo v2 évolue : certaines pages très récentes (politique OPA, plugins, TV en direct...) restent accessibles via la console web intégrée.

## Limites connues

- Aucun test sur appareil ou émulateur n'a été fait dans l'environnement de développement : l'interface Compose n'a pas été vérifiée visuellement.
- La restauration de sauvegarde n'est pas exposée par l'API v2 ; elle passe par la console web.
- La réinitialisation de mot de passe renvoie un lien à partager manuellement (`delivery: "link"`).
