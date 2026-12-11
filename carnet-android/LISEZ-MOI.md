# Carnet 9 jours, application native, étape 1

Cette étape pose les fondations : stockage local, import de ta sauvegarde du site, export, et un écran de contrôle des chiffres. Il n'y a pas encore de séances ni de ceinture dans cette version.

## Garanties de cette version
- Aucune permission réseau dans le manifeste : l'application ne peut pas envoyer tes données hors du téléphone.
- `allowBackup=false` : pas de copie automatique vers le cloud Google.
- Données dans l'espace privé de l'application (`carnet9j.json`), écriture atomique avec une copie `.prev` de la version précédente.
- Si le fichier de données est illisible, l'application n'écrit rien tant que tu n'as pas importé une sauvegarde.

## Installer
1. Dans ton dépôt GitHub, ajoute le dossier `carnet-android/` et le fichier `.github/workflows/build-carnet.yml`. N'ajoute JAMAIS ta sauvegarde (elle contient tes données de santé).
2. Onglet Actions, workflow « Compiler l'APK Carnet 9 jours », Run workflow. Télécharge l'artefact `carnet-apk`, décompresse, installe `app-debug.apk` (autoriser les sources inconnues).

## Migrer tes données
1. Sur le site : onglet Sauvegarde, « Copier la sauvegarde ».
2. Dans l'application : « Importer depuis le presse-papiers » (ou « Importer ma sauvegarde » si tu as un fichier .json).
3. Contrôle : compare l'écran « Contrôle » avec le site le même jour (FC max retenue, FC de repos, zones, séance du jour, quantités). Tout écart est à me signaler.
4. Le site reste intact : rien n'est supprimé de son côté.

## Ce qui a été testé (ici)
- Règles métier Java comparées au code du site : 33'151 valeurs identiques sur 6 jeux de données d'EXEMPLE (inventés) et 6 dates.
- JSON, import, rejets, stockage atomique, reprise sur copie : 37 vérifications.
- Compilation du code Android contre android.jar (pas de construction complète de l'APK ici).

## Non testé
- La construction Gradle réelle et l'exécution sur téléphone (première exécution à faire par toi).
- Tes vraies données : à contrôler à l'étape 3 ci-dessus.
