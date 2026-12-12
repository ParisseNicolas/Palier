# Carnet 9 jours, application native, étape 3 : ceinture, séance guidée, test rampe

Nouveau : séance guidée à vélo (facile et fractionné) avec la ceinture, voix en français, minuteur qui continue écran verrouillé, test rampe (Profil), enregistrement des FC dans les journaux et dans « Séances mesurées », reprise d'une séance interrompue. Reste pour l'étape 4 : mesure du matin (HRV), calcul de reprise après interruption. Pour ces deux fonctions, continue d'utiliser le site.

## Installer
Même clé de signature que l'étape 2 : ce APK s'installe PAR-DESSUS l'étape 2, sans perte de données (versionCode 3). Si Android refuse, c'est que l'étape 2 n'a pas été installée avec cette clé : sauvegarde (Profil, « Exporter une copie »), désinstalle, installe, réimporte.
Au premier lancement d'une séance, l'application demande « Appareils à proximité » (Bluetooth) et les notifications. Le Bluetooth est demandé même pour une séance sans ceinture (Android 14 l'exige pour le service de séance). Les notifications peuvent être refusées sans conséquence sur la séance.

## Utiliser
- Séance : bouton « Séance guidée » dans le panneau Cardio. Zone cible calculée comme sur le site.
- Ceinture : « Connecter la ceinture » (recherche 10 s), ensuite « Ceinture habituelle » sans nouvelle recherche. Ferme Chrome et toute application Polar avant : une ceinture n'accepte qu'une connexion.
- Écran verrouillé : le service au premier plan garde la ceinture, le minuteur et la voix. Une notification « séance en cours » est visible pendant la séance ; la toucher ramène à l'écran.
- Test rampe : Profil, panneau « Test rampe » (puissances, puis « Préparer le test »).
- Si l'application est arrêtée pendant une séance, un brouillon (écrit toutes les 10 s) est proposé dans l'écran Séance : enregistrer ou supprimer.
- Audio : la voix se superpose à la musique (aucun réglage du focus audio, choix confirmé).

## Garanties
- Aucune permission réseau, pas de sauvegarde cloud Google (`allowBackup=false`).
- Données dans l'espace privé de l'application, écriture atomique avec copie `.prev`.
- Si le fichier est illisible, rien n'est écrit tant que tu n'as pas importé une sauvegarde.
- La clé `app/debug.keystore` est une clé de TEST publique (mot de passe « android »). Elle sert à rendre les mises à jour possibles, pas à protéger l'application.

## Installer
1. Dans ton dépôt, remplace le dossier `carnet-android/` par celui de ce paquet et garde `.github/workflows/build-carnet.yml`. N'ajoute JAMAIS ta sauvegarde.
2. Actions, « Compiler l'APK Carnet 9 jours », Run workflow, artefact `carnet-apk`, installe `app-debug.apk`.

## Ce qui a été testé ici
- Moteurs de séance guidée et de test rampe (Java) contre le code du site : 14 scénarios (fractionné complet, sans ceinture, facile, sauts de phase, pauses, coupures de signal, contact perdu, arrêt pendant le décompte, sans FC max, rampe complète, « Je ne tiens plus », arrêts) rejoués avec les mêmes mesures de FC et la même horloge simulée. 44'150 valeurs comparées, 0 écart : annonces vocales (texte et instant), affichage toutes les 5 s et après chaque action, statistiques, courbe, phases, brouillon et reprise, propositions de FC max, état final du fichier de données (identifiants aléatoires masqués).
- Lecture d'une mesure de ceinture (norme 0x2A37) : 9 cas.
- Tout le code Android compile contre android.jar. Les tests des étapes 1 et 2 restent valables (fichiers inchangés, sauf Actions.java qui a gagné des méthodes).

## Non testé (à vérifier sur ton téléphone)
- Tout ce qui touche à Android lui-même : écran de séance (cadran, boutons, graphique), demandes de permissions, service au premier plan, notification, wake lock, reconnexion de la ceinture, voix (synthèse vocale du téléphone, voix française installée ?). Je n'ai ni téléphone ni émulateur ici.
- Hypothèse (JUGEMENT, 85 à 95 % de chances qu'elle tienne) : une séance de 75 min écran verrouillé reste sans trou ; l'essai de 80 min du 11 décembre l'a montré pour la ceinture seule. Ce qui n'est pas prouvé : minuteur et voix écran éteint. Signe qui démentirait l'hypothèse : une annonce en retard de plus de 2 s ou absente après écran éteint.
- Le premier démarrage de la synthèse vocale peut être lent : elle est chauffée à l'ouverture du service, avant le décompte.
- Les valeurs RR (intervalles entre battements) ne sont pas lues ici : elles servent à la mesure du matin (étape 4).

## Différences volontaires avec le site
- L'écran reste allumé tant que la page de séance est visible (comme le site), mais la séance ne dépend plus de lui.
- Le bouton Retour est neutralisé pendant une séance (Pause ou Arrêter), pour éviter un arrêt par erreur ; « Arrêter » demande une seconde touche.
- Ceinture mémorisée dans un réglage de l'application, hors du fichier de données (donc absente de la sauvegarde).
