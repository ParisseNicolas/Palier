# Carnet 9 jours, application native, étape 2 : les cinq écrans

Écrans : Séance, Plan, Suivi, Profil (avec FC max et sauvegarde) et Séances mesurées (depuis Suivi). Pas encore de ceinture, de séance guidée, de test rampe, de mesure du matin ni de calcul de reprise après interruption (étapes 3 et 4) : pour ces fonctions, continue d'utiliser le site.

## AVANT d'installer (important)
L'APK de l'étape 1 et celui-ci sont signés avec des clés différentes, donc Android refusera d'installer par-dessus. Il faut désinstaller l'étape 1, ce qui efface ses données. Rien n'est perdu si tu as ta sauvegarde : sur le site, onglet Sauvegarde, « Copier la sauvegarde », puis dans la nouvelle application « Importer depuis le presse-papiers ». (Ou, avant de désinstaller, « Exporter une copie » dans l'étape 1.) À partir de cette version, la clé de signature est fixe : les versions suivantes s'installent par-dessus sans perte.

## Garanties
- Aucune permission réseau, pas de sauvegarde cloud Google (`allowBackup=false`).
- Données dans l'espace privé de l'application, écriture atomique avec copie `.prev`.
- Si le fichier est illisible, rien n'est écrit tant que tu n'as pas importé une sauvegarde.
- La clé `app/debug.keystore` est une clé de TEST publique (mot de passe « android »). Elle sert à rendre les mises à jour possibles, pas à protéger l'application.

## Installer
1. Dans ton dépôt, remplace le dossier `carnet-android/` par celui de ce paquet et garde `.github/workflows/build-carnet.yml`. N'ajoute JAMAIS ta sauvegarde.
2. Actions, « Compiler l'APK Carnet 9 jours », Run workflow, artefact `carnet-apk`, installe `app-debug.apk`.

## Ce qui a été testé ici
- Règles métier Java contre le code du site : 33'151 valeurs identiques (6 jeux d'EXEMPLE, 6 dates).
- 62 actions (maxes, réglages, plan, séries, cardio, FC max, nouveau macro-cycle, suppression) rejouées sur le site et en Java : état identique à l'octet près après chaque action.
- Graphiques (courbes de séances, minutes de cardio, FC de repos) : géométrie identique au site sur 13 cas.
- Stockage, import, rejets : 37 vérifications.
- Tout le code Android compile contre android.jar.

## Non testé (à vérifier sur ton téléphone)
- L'affichage lui-même : mise en page, tailles, couleurs clair et sombre, clavier, défilement. Je n'ai aucun moyen d'exécuter l'interface ici.
- La construction Gradle réelle.
- Tes vraies données : compare avec le site le même jour (Profil > « Afficher le contrôle des chiffres », puis chaque écran).

## Différences volontaires avec le site
- La FC max se saisit dans le Profil (le site a une page Test séparée, qui contient aussi le test rampe, à l'étape 3).
- Les tableaux défilent horizontalement ; les sections « Pourcentages par cycle » et « Cardio par jour » se déplient avec un bouton.
- « 1er » pour le premier du mois dans les dates longues (le Chrome de test écrit « 1 »).
