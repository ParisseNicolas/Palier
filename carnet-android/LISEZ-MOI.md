# Carnet 9 jours, application native, étape 4 : mesure du matin et reprise après interruption

Nouveau : mesure du matin (FC de repos et HRV, RMSSD) à la ceinture, avec ouverture automatique à chaque ouverture de l'application tant qu'elle n'est pas faite, et calcul de la reprise après une interruption (onglet Plan). Avec cette étape, toutes les fonctions du site existent dans l'application. Reste l'étape 5 : bascule et retrait du site.

## Installer
Même clé de signature : s'installe par-dessus l'étape 3 (versionCode 4), sans perte de données. Aucune nouvelle permission sauf VIBRATE (vibration de fin de mesure).

## Utiliser
- Mesure du matin : l'écran s'ouvre à chaque ouverture de l'application, à toute heure, tant que la mesure du jour n'existe pas. Il cesse de s'ouvrir dès que la mesure du jour est enregistrée, ou que tu touches « Pas aujourd'hui » (mémorisé jusqu'au lendemain, même si l'application est fermée puis rouverte). Retour, « Fermer » ou « Ne pas enregistrer » ne mémorisent rien : il se rouvrira à la prochaine ouverture. Le bouton « Mesurer avec la ceinture » du panneau Réveil (onglet Séance, jour courant) reste disponible. Choisis allongé ou assis et garde la même position chaque jour.
- Pendant la mesure l'écran reste allumé ; le quitter ou le verrouiller l'interrompt (même règle que le site).
- Reprise après interruption : onglet Plan, panneau « Interruption » : durée en jours (1 à 365), « Calculer la reprise », choix du type (un type est proposé selon la durée), aperçu, « Appliquer la reprise ». Aucune modification avant ce dernier bouton.

## Garanties
- Aucune permission réseau, pas de sauvegarde cloud Google (`allowBackup=false`).
- Données dans l'espace privé de l'application, écriture atomique avec copie `.prev`.
- Si le fichier est illisible, rien n'est écrit tant que tu n'as pas importé une sauvegarde.
- Depuis la version 0.7, la clé de test publique n'est plus utilisée : l'APK est signé par une clé privée gardée dans les secrets GitHub (voir « Version 0.7 »). Les versions 0.1 à 0.6 étaient signées par la clé de test publique.

## Installer
1. Dans ton dépôt, remplace le dossier `carnet-android/` par celui de ce paquet et garde `.github/workflows/build-carnet.yml`. N'ajoute JAMAIS ta sauvegarde.
2. Actions, « Compiler l'APK Carnet 9 jours », Run workflow, artefact `carnet-apk`, installe `app-debug.apk`.

## Ce qui a été testé ici
- Reprise après interruption (Java) contre le site : 384 combinaisons (8 plans, 12 durées, 4 types) ; 336 aperçus identiques (1'162 lignes de texte, types proposés) et 84 applications dont l'état complet du fichier de données est identique à l'octet près (archivage des cycles, maxes réduits, nouveau macro-cycle). 48 cas refusés par le site (plan commençant dans le futur) : message reproduit dans l'application, comparé à la main.
- Mesure du matin (Java) contre le site : 15 scénarios rejoués avec les mêmes trames Bluetooth (FC 8 et 16 bits, énergie, contact, intervalles RR), horloge simulée : mesures valides, trop d'artefacts, limite à 4,5 %, trou de signal, contact perdu, aucune donnée, trop peu de battements, hors créneau, remplacement d'une mesure existante, repère sur 7 jours avec et sans 3 mesures. Plus 124 séries d'intervalles RR passées à la fonction de calcul des deux côtés. 2'439 valeurs comparées. Après le changement 4c (plus de créneau), 2 écarts attendus subsistent, tous deux dans le scénario hors créneau (enregistrement désormais autorisé à toute heure).
- Les tests des étapes 1 à 3 restent valables.
- Tout le code Android compile contre android.jar.

## Non testé (à vérifier sur ton téléphone)
- L'écran de mesure du matin, l'ouverture automatique, la vibration, l'aperçu de reprise dans l'onglet Plan (mise en page), les permissions Bluetooth de la mesure. Je n'ai ni téléphone ni émulateur ici.
- Le protocole de mesure (90 s de stabilisation, 60 s d'enregistrement, écart de 20 % pour écarter un intervalle, limite de 5 % d'artefacts) reprend le site tel quel : seuils choisis, non validés (JUGEMENT, déjà indiqué dans le site).
- Mesure du matin avec la ceinture qui change de statut Bluetooth en cours de route : couvert seulement par la règle « silence de plus de 5 s = mesure interrompue ».

## Différences volontaires avec le site
- L'écran reste allumé tant que la page de séance est visible (comme le site), mais la séance ne dépend plus de lui.
- Le bouton Retour est neutralisé pendant une séance (Pause ou Arrêter), pour éviter un arrêt par erreur ; « Arrêter » demande une seconde touche.
- Ceinture mémorisée dans un réglage de l'application, hors du fichier de données (donc absente de la sauvegarde), ainsi que la position (allongé ou assis) de la mesure du matin.
- Ouverture automatique de la mesure du matin : une fois par jour et par démarrage de l'application (le site la rouvre à chaque retour sur la page tant que la mesure manque).
- L'aperçu de reprise reste affiché quand tu changes d'onglet et reviens.


## Version 0.5 : échauffement et chronomètre
- Échauffement : dans le panneau Force de l'onglet Séance, ligne « Échauffement » repliée au début de chaque séance (touche pour déplier). Séries : 15 × 40 %, 8 × 60 %, 5 × 75 %, 2 × 85 %, 1 × 100 % de la charge la plus lourde de la séance (la plus forte des trois séries de travail prévues), arrondie au même pas que les séries de travail. Sans max renseigné pour le mouvement : pourcentages seuls. L'état déplié n'est gardé qu'en mémoire : replié à chaque nouveau jour de séance, après « Terminer la séance » et au redémarrage de l'application.
- Chronomètre : barre fixe au-dessus du menu, sur tous les onglets. « Lancer » démarre, « Relancer » (ou toucher les chiffres) repart de 00:00 en un clic, « Arrêter » remet à zéro. Il compte en avant, sans son ni vibration.
- Testé : calculs des charges et formats du chrono (tests/WarmupChronoCheck.java, 24 vérifications) et compilation. Non testé : l'affichage sur téléphone.

## Version 0.6 : suivi de la force en notification
- La barre du chronomètre n'apparaît que si le jour affiché a une section force, et disparaît quand la dernière série est validée. Elle est visible sur tous les onglets.
- « Lancer » démarre le chrono et affiche une notification : chrono, série courante (orange) et série suivante (bleu). La suite est les 5 séries d'échauffement puis les séries de travail prévues, avec charges arrondies comme dans l'onglet Séance.
- Un toucher sur la notification valide la série courante, relance le chrono et passe à la suivante. Une série de travail est inscrite dans le carnet avec les reps et la charge prévues (comme « Valider comme prévu », pour cette série seule). Une série d'échauffement n'écrit rien dans le carnet : la progression est gardée dans les réglages de l'application, hors du fichier de données (même format que le site).
- Après la dernière série, la notification et la barre disparaissent. La séance n'est pas marquée « terminée » : touche « Terminer la séance » toi-même.
- « Relancer » (barre) remet le chrono à zéro sans valider de série. « Arrêter » retire la notification et garde la série courante : « Lancer » reprend là où tu étais.
- Le chrono et la série courante sont conservés si l'application est fermée ou le téléphone redémarré (l'heure de départ est enregistrée).
- Limites connues : sur écran verrouillé, Android demande normalement de déverrouiller avant d'exécuter le toucher. Depuis Android 14, une notification peut être balayée par l'utilisateur : « Lancer » la réaffiche. Autorisation de notifications demandée au premier « Lancer » (Android 13 et plus).
- Testé : suite des 8 étapes, charges d'échauffement, écriture des séries de travail, absence d'écriture pour l'échauffement (tests/SeqCheck.java, données d'exemple fictives), compilation avec une classe R de remplacement. Non testé ici : mise en page XML de la notification (res/layout/notif_seq.xml, non compilée sans les outils de ressources Android), couleurs, toucher, écran verrouillé, autorisation. Le premier build GitHub Actions les compilera.

## Version 0.7 : mise à jour par GitHub et clé privée

Ce que change cette version pour la confidentialité : l'application reçoit la permission INTERNET (et celle d'installer des paquets). Le réseau n'est utilisé que par le bouton « Vérifier les mises à jour » du Profil : il contacte api.github.com puis github.com (adresse IP visible de GitHub, aucune donnée de santé envoyée). Rien ne se lance tout seul. Le code est public et relisible dans `Updater.java`.

### Fonctionnement
- À chaque push qui touche `carnet-android/`, le workflow compile un APK signé et publie une Release GitHub `build-N` (N = versionCode). Si la Release existe déjà, il ne fait rien : augmente `versionCode` à chaque version à publier.
- Profil, panneau « Mise à jour » : « Vérifier les mises à jour » compare le build installé à la dernière Release. S'il y en a une plus récente, « Télécharger et installer » apparaît. Android demande sa propre confirmation. Android n'accepte l'APK que s'il est signé par la même clé que l'application installée.
- Au premier « Télécharger et installer », Android envoie vers le réglage « Installer des applications inconnues » : autorise Carnet, reviens, touche à nouveau.
- Refusé pendant une séance guidée, un test de rampe ou un suivi de force en cours (l'installation ferme l'application).

### Mise en place de la clé privée (une seule fois)
La clé ne doit jamais entrer dans le dépôt. Sur un ordinateur avec Java 17 (commande `keytool`) :
1. `keytool -genkeypair -v -keystore carnet-release.jks -alias carnet -keyalg RSA -keysize 2048 -validity 10000` : choisis un mot de passe (le même pour le fichier et pour la clé, quand on te le demande).
2. Sauvegarde `carnet-release.jks` et le mot de passe dans un endroit privé (gestionnaire de mots de passe). Perdre ce fichier oblige à désinstaller l'application et à réimporter une sauvegarde.
3. `base64 -w0 carnet-release.jks > carnet-release.b64` (macOS : `base64 -i carnet-release.jks -o carnet-release.b64`).
4. Dans GitHub, Settings, Secrets and variables, Actions, crée quatre secrets : `KEYSTORE_B64` (contenu du fichier .b64), `KEYSTORE_PASSWORD`, `KEY_ALIAS` (carnet), `KEY_PASSWORD` (le même mot de passe). Avec le CLI : `gh secret set KEYSTORE_B64 --repo ParisseNicolas/Palier < carnet-release.b64`, puis les autres.
5. Supprime `carnet-release.b64` de l'ordinateur.

### Passage à la nouvelle clé (une seule fois, les données seront effacées)
Android refuse d'installer une version signée par une autre clé par-dessus l'ancienne. Donc :
1. Dans l'ancienne application : Profil, « Exporter une copie » (ou copie dans le presse-papiers). Garde ce fichier chez toi, jamais dans un dépôt.
2. Une fois les secrets créés et la Release `build-9` publiée, désinstalle l'ancienne application (ses données sont effacées), installe `carnet-9.apk` téléchargé depuis la Release.
3. Profil, « Importer depuis le presse-papiers » ou « Importer un fichier .json », puis vérifie le contrôle des chiffres.
Ensuite, les mises à jour se font par le bouton.

### Testé / non testé
- Testé : lecture de la réponse de l'API (tag, adresse de l'APK, refus d'une adresse hors du dépôt ou en http), comparaison de versions (tests/UpdaterCheck.java, 15 vérifications), extraction de versionCode et versionName par le script du workflow, aller-retour base64 d'une clé de test, syntaxe YAML du workflow, compilation.
- Non testé ici : le workflow lui-même (il ne s'exécute que sur GitHub), la signature avec ta clé, le téléchargement, la fenêtre d'installation d'Android, l'autorisation « applications inconnues », l'éventuelle analyse de Google Play Protect.

## Version 0.7.1 : texte de la notification raccourci
- Ligne courante « Éch. 2/5 · 8 × 52,5 kg » ou « Série 1/3 · 5 × 65 kg » ; ligne suivante « Puis 5 × 62,5 kg » ou « Puis série 1 : 5 × 65 kg ». Tractions : charge lestée en « +5 kg » (« PdC » au poids de corps). Sans max renseigné : pourcentage seul.
- Chrono 22 sp et textes 15 sp et 13 sp (au lieu de 26, 16 et 14).
- Testé : longueur maximale des lignes sur 4 cycles, 4 charges (jusqu'à 192,5 kg) et tractions ou non : 25 caractères pour la courante, 28 pour la suivante (avant : jusqu'à 31 et 44 environ). Non testé : l'affichage réel sur ton téléphone (largeur variable selon l'écran et la taille de police du système).

## Version 0.7.2 : bouton « Série faite » dans la notification
- Sur écran verrouillé, Android demande le code de déverrouillage quand on touche le corps de la notification. Cela ne peut pas être supprimé pour ce toucher.
- Un bouton « Série faite » est ajouté à la notification. Il fait la même chose que le toucher. Il est déclaré comme n'exigeant pas d'authentification (Android 12 et plus). La documentation Android précise que, dans ce cas, c'est le système qui décide si l'authentification est exigée : le résultat peut varier selon le téléphone. Le bouton s'affiche quand la notification est dépliée (glisser vers le bas sur la notification).
- Testé : compilation. Non testé : le comportement sur écran verrouillé.

## Version 0.8 : échauffement au TM et réinitialisation de la séance de force
- L'échauffement est maintenant tout en haut de la section Force (replié au début de chaque séance). Suite : 2 min de cardio (chrono seul, sans mesure de FC), puis 5 × 40 % TM, 5 × 50 % TM, 3 × 60 % TM. Cela remplace l'échauffement de la version 0.5.
- TM (training max) = max du mouvement × coefficient TM des réglages (90 % par défaut), quel que soit le mode de référence choisi. Charges arrondies au pas des charges. Sans max renseigné : pourcentages seuls.
- La notification suit la même suite : cardio 2 min, 3 échauffements, puis les séries de travail (7 étapes). Un toucher ou « Série faite » valide l'étape courante et relance le chrono. Le cardio et l'échauffement n'écrivent rien dans le carnet.
- Nouveau bouton « Réinitialiser la séance de force » en bas de la section Force. Une fenêtre demande confirmation. Elle efface les séries saisies et l'état « séance faite » du jour, arrête le chrono et la notification, et remet le suivi au début. Les notes sont conservées.
- Une progression de suivi enregistrée avec l'ancienne suite (8 étapes) est ignorée : le suivi repart du début.
- Testé : charges au TM, suite de 7 étapes, écriture des seules séries de travail, effacement par la réinitialisation avec note conservée, longueur des lignes de la notification (25 et 28 caractères au plus), compilation (tests/WarmupChronoCheck.java, SeqCheck.java, NotifTextCheck.java). Non testé : la fenêtre de confirmation et l'affichage sur téléphone.

### Version 0.8 (suite) : « + » sur la dernière série et alertes de couleur du chrono
- Dernière série de travail de chaque mouvement : « 5+ reps … (maximum de reps) » dans la section Force et « 5+ » dans la notification. Cela remplace l'ancien réglage `amrap` (désormais sans effet) et s'applique aussi au cycle de récupération. Valider une série par la notification ou « Valider comme prévu » inscrit les reps prévues (5) : corrige le champ « Reps faites » si tu en as fait plus.
- Chrono, barre de l'application : orange à partir de 2 min, rouge vif à partir de 5 min (couleur du texte).
- Chrono, notification : même logique. La notification est remise à jour à 2 min puis à 5 min par une alarme. Pour que ce soit à l'heure, Android doit autoriser « Alarmes et rappels » pour Carnet : la page de réglage s'ouvre une seule fois au premier « Lancer ». Sans cette autorisation, Android peut retarder la mise à jour de plusieurs minutes (la barre dans l'application reste exacte).
- La ligne courante de la notification passe du orange au vert, pour que l'orange et le rouge ne signifient que les alertes.
- Testé : niveaux et délais d'alerte, « + » sur la seule dernière série (courante et suivante), longueur des lignes (26 et 29 caractères au plus), compilation. Non testé : alarmes, couleurs réelles, page « Alarmes et rappels », affichage sur téléphone. La mise en page de la notification (trois chronomètres superposés dont un seul est visible) sera compilée au prochain build.

## Version 0.9 : écran de suivi de la force
- « Lancer » (barre du chrono) ouvre maintenant un écran de suivi, avec les mêmes informations que la notification : chrono en grand (orange après 2 min, rouge vif après 5 min), étape courante en vert, étape suivante en bleu, numéro d'étape sur 7.
- Gros bouton « Série faite » : même effet qu'un toucher sur la notification (valide l'étape, relance le chrono, passe à la suivante). Autres boutons : « Relancer le chrono », « Arrêter le suivi » (retire la notification, garde l'étape courante), « Retour à l'application » (le suivi continue en notification).
- L'écran reste allumé tant qu'il est affiché. Il se ferme tout seul après la dernière étape ou si le suivi est arrêté (par exemple par la réinitialisation de la séance).
- Pour rouvrir l'écran : toucher les chiffres du chrono dans la barre pendant un suivi (avant : cela relançait le chrono, ce que fait toujours le bouton « Relancer »).
- Au tout premier « Lancer », si Android doit ouvrir la page « Alarmes et rappels », l'écran de suivi ne s'ouvre pas tout de suite : reviens dans l'application et touche les chiffres du chrono.
- Testé : titres et détails des étapes (tests/SeqCheck.java), compilation. Non testé : l'affichage et les boutons sur téléphone.

## Version 1.0 : séance guidée de force à deux états, écran épuré, correctif de la mesure du matin
- Mesure du matin : « Commencer » vérifie d'abord que le Bluetooth est actif (sinon message, rien ne démarre). Avant, avec une ceinture déjà mémorisée, l'écran « Connexion à la ceinture » démarrait sans contrôle. Désormais, sans abonnement à la ceinture au bout de 20 s, ou si le Bluetooth est coupé en route, la mesure s'arrête avec un message et le retour à l'introduction.
- La barre du chrono dans la séance est remplacée par un bouton « Séance guidée » (visible sous les mêmes conditions : jour avec section force, suivi non terminé). Il démarre ou reprend le suivi et ouvre l'écran de suivi. L'ancien chrono, « Lancer », « Relancer » et « Arrêter » de la barre disparaissent ; « Arrêter le suivi » est dans l'écran de suivi.
- Deux états, pour l'écran et la notification : « série à faire » (aucun chrono, la notification affiche « GO ») et « repos » (le chrono tourne entre deux séries). Le cardio de 2 min reste chronométré. Déroulé : cardio, [série, repos] répétés, aucun repos après la toute dernière série. Seules les séries de travail s'inscrivent au carnet, une seule fois. Bouton principal : « Cardio terminé », « Série faite » puis « C'est parti » (fin du repos). Les alertes de couleur (2 min, 5 min) s'appliquent au chrono de repos.
- Écran de suivi épuré : nom de l'exercice, pastilles de progression (faites pleines, courante cerclée), chrono en grand pendant le repos, puis une liste en fondu : série faite (discrète, avec coche), série à faire (centrée, grande, verte), série d'après (discrète, bleue). Chaque ligne indique l'exercice. Un bouton principal, deux liens discrets (« Retour », « Arrêter le suivi »). La liste glisse en se fondant à chaque changement d'étape.
- Mise à jour refusée tant qu'un suivi de force est actif (et plus seulement quand le chrono tourne).
- Testé : déroulé complet à deux états et nombre d'écritures (tests/SeqCheck.java, 3 séries écrites une fois), libellés, longueur des lignes de la notification, compilation. Non testé : tout l'affichage et les animations sur téléphone, la mise en page XML de la notification (compilée au build), la mesure du matin sans Bluetooth (logique Android, non exécutable ici).

### Version 1.0.1 : bouton « Séance guidée » invisible
- Cause : la visibilité du bouton n'était calculée qu'à la création de l'écran (données pas encore chargées, donc masqué) et le rafraîchissement périodique avait été retiré en 1.0. Elle est maintenant recalculée à chaque affichage de l'écran (changement de jour, retour dans l'application).
- Le bouton est dans le pied de l'écran Séance, au-dessus de la barre de navigation, visible si le jour affiché a une section force et que le suivi n'est pas terminé. Testé : compilation seulement, pas l'affichage.

### Version 1.0.2 : bouton « Séance guidée » dans la section Force
- Le bouton flottant au-dessus de la barre de navigation est supprimé. « Séance guidée » est maintenant dans la liste des boutons de la section Force, au-dessus de « Valider comme prévu » et « Terminer la séance », comme pour une séance de cardio. Il disparaît une fois toutes les étapes validées.
- Testé : compilation seulement, pas l'affichage.

## Version 1.0.3 : suppression de l'état « série à faire » et du bouton « C'est parti »
- Un seul bouton principal : « Cardio terminé » puis « Série faite ». Le chrono tourne pendant le cardio, ne tourne pas avant la première série, puis repart de zéro à chaque « Série faite » (repos jusqu'à la série suivante) et s'arrête après la toute dernière. Plus de « GO » dans la notification ni de « À toi de jouer » dans l'écran.
- Avant la première série, le chrono de l'écran s'affiche à 00:00 en gris. La liste en fondu est inchangée.
- Testé : déroulé complet (chrono présent au cardio, absent à la 1re série, présent ensuite, 3 séries écrites une fois), compilation. Non testé : l'affichage sur téléphone.

## Version 1.1 : « GO » à la place du chrono avant la première série, retour à une étape
- Avant la première série (après le cardio, chrono non lancé), l'écran de suivi affiche « GO » en vert à la place du chrono, et la notification affiche « GO » à la place du chrono. Le chrono revient après la première « Série faite ».
- Les pastilles du haut de l'écran de suivi sont cliquables : un toucher sur une étape déjà passée y ramène le suivi (les étapes à venir ne réagissent pas). Retour au cardio : le chrono repart ; retour à une série : « GO ».
- Si le retour efface des séries de travail déjà inscrites au carnet, elles sont effacées (séries de l'étape visée et des suivantes) et un message l'indique (« 2 séries effacées du carnet »), sans demande de confirmation. Revenir sur un échauffement ou un cardio n'efface rien. Le jour reste marqué « séance faite » s'il l'était.
- Testé : calcul des séries à effacer, effacement réel dans le carnet (séries 2 et 3 effacées, 1 conservée), règle du « GO », compilation. Non testé : le toucher sur les pastilles, le message et l'affichage sur téléphone.

## Version 1.2 : Palier, nom de l'exercice dans la notification, cardio seul
- L'application s'appelle maintenant Palier (nom sous l'icône, titre de l'écran Séance, notification de séance guidée, messages). L'identifiant technique (app.carnet.c9j), le fichier de données, le nom de la sauvegarde et le nom des fichiers APK ne changent pas : cela garde la mise à jour par-dessus l'installation existante et les données.
- Écran de suivi : sur la ligne de cardio, le sous-titre est « Cardio » seul, sans nom d'exercice (1.2.1 ; en 1.2 j'avais retiré à tort la ligne « échauffement 1/3 »). La ligne d'après reste affichée.
- Notification : une ligne avec le nom de l'exercice au-dessus de la série courante.
- Couleur du chrono de la notification : sur ton téléphone, à 2 min 48 le chrono de la notification était encore blanc. La couleur ne change que par une alarme programmée à 2 min et 5 min. Sans l'autorisation « Alarmes et rappels », Android peut la retarder de plusieurs minutes. Cause NON CONFIRMÉE (hypothèse principale, JUGEMENT 60 à 80 %). L'écran de suivi affiche désormais un lien orange « Alarmes exactes non autorisées… » quand l'autorisation manque : le toucher ouvre la page de réglage. La couleur dans l'écran de suivi, elle, est exacte.
- Testé : compilation, tests existants. Non testé : notification (nouvelle ligne, couleurs), lien d'autorisation, affichage.

## Version 1.3 : « Valider comme prévu » fusionné dans « Terminer la séance »
- Le bouton « Valider comme prévu » disparaît (force et cardio). « Terminer la séance » marque la séance faite et remplit seulement les champs vides avec le prévu : reps et charge prévues pour la force, durée prévue pour le cardio. Les valeurs saisies sont conservées (avant, « Valider comme prévu » écrasait les saisies par le prévu). « Rouvrir la séance » est inchangé.
- Perte : on ne peut plus remplacer d'un coup des valeurs saisies par le prévu ; il faut les effacer champ par champ, ou utiliser « Réinitialiser la séance de force ».
- Testé : saisies conservées, vides remplis, marquage « faite », cardio (tests/SeqCheck.java), compilation. Non testé : affichage sur téléphone.

### Version 1.3.1 : bande blanche en haut de l'écran
- Cause : le thème de l'application est clair, donc la barre d'état restait blanche avec des icônes blanches (illisibles) au-dessus de l'interface sombre. La barre d'état et la barre de navigation prennent maintenant la couleur de fond de l'application, avec des icônes claires en mode sombre et foncées en mode clair (tous les écrans).
- Testé : compilation seulement, pas l'affichage.
- « Rouvrir la séance » et « Réinitialiser la séance de force » ne sont pas fusionnés : le premier retire seulement le marquage « séance faite » (séries conservées), le second efface aussi les séries et arrête le suivi.

## Version 1.4 : boutons courts
- Boutons de la section Force et de la section Cardio : « 🚀 Go ! » (ancien « Séance guidée »), « 🏁 Terminé ! » (ancien « Terminer la séance »), « ↩ Rouvrir » (ancien « Rouvrir la séance »), « ↺ Recommencer » (ancien « Réinitialiser la séance de force »). La fenêtre de confirmation de « Recommencer » garde son texte complet.
- Rectification : « Rouvrir » ne rend pas la séance modifiable (les champs le sont toujours). Il retire seulement le marquage « séance faite », qui alimente la coche du Plan, les décomptes du Suivi et les règles d'adaptation du programme.
- Testé : compilation. Non testé : l'affichage des symboles sur téléphone (dépend de la police du système).

## Version 1.5 : séance faite verrouillée, bouton d'édition en bulle
- Une séance faite (force ou cardio) n'est plus modifiable : les champs de saisie sont grisés et désactivés. Le bouton « ↩ Rouvrir » disparaît ; à la place, une bulle ronde « ✎ » en haut à droite de la carte (visible seulement quand la séance est faite).
- Un toucher sur la bulle rouvre la séance (retire le marquage « faite », comme l'ancien « Rouvrir ») et passe la carte en mode édition : fond teinté et contour de la couleur de la section (orange pour la force, bleu pour le cardio), mention « Mode édition » sous le titre. Les champs sont modifiables ; « 🏁 Terminé ! » referme la séance (saisies conservées, vides remplis par le prévu) et verrouille de nouveau.
- Le bouton « 🚀 Go ! » de la force est masqué quand la séance est faite. Le mode édition est gardé en mémoire seulement : après un redémarrage de l'application, une séance rouverte et non terminée s'affiche comme une séance normale non terminée.
- « ↺ Recommencer » reste disponible.
- Testé : compilation seulement, pas l'affichage ni le verrouillage des champs sur téléphone.

## Version 1.6 : séances guidées cardio, pastilles et facile avec chauffe et retour au calme
- Vélo facile (20 min et plus) : échauffement de 5 min, allure calme, retour au calme de 5 min, le tout compris dans la durée prévue (45 min = 5 + 35 + 5). Les messages d'allure (« Accélère / Ralentis ») ne se déclenchent que pendant l'allure calme, jamais pendant la chauffe ni le retour au calme. Sous 20 min : une seule phase, comme avant. La zone facile reste affichée pendant la chauffe et le retour au calme.
- Pastilles de progression en haut de l'écran de séance guidée (facile : 3, fractionné : 9, une par phase, la phase en cours cerclée). Même composant que l'écran de suivi de la force (Dots.java). Non cliquables : le saut de phase du fractionné reste sur les flèches.
- Fractionné : aucun changement de moteur. Le code contenait déjà un retour au calme de 10 min sans message d'allure ni pendant l'échauffement ni pendant le retour au calme. Si le message d'allure se déclenche quand même dans ta séance, dis-moi à quel moment (phase affichée, durée écoulée).
- Programme_9_jours.md, section 4.2, mis à jour.
- Testé : structure des phases (facile 45 et 15 min, fractionné), absence de message d'allure hors partie centrale (simulation FC à 150 bpm au-dessus de la zone facile), pastilles pendant le décompte et chaque phase, compilation (tests/GuidedPhasesCheck.java). Non testé : l'affichage, la voix, une vraie séance. La parité avec le site (qui garde un facile en une phase) ne vaut plus pour le facile de 20 min et plus.

## Version 1.7 : HRV dans l'alerte de surcharge et courbe de tendance
- Alerte (option « condition supplémentaire », choix de l'utilisateur) : à la règle d'origine (force en baisse sur 2 cycles et FC de repos au-dessus de la base) s'ajoute, quand la HRV est mesurée, une HRV basse sur ces 2 cycles : moyenne de ln RMSSD des 7 derniers jours du cycle (3 mesures minimum, même position que la base) sous la base moins 0,5 écart-type. Base HRV : moyenne et écart-type de ln RMSSD sur les 30 jours avant le macro-cycle (7 mesures minimum, même position), figée par macro-cycle dans le plan (clé hrvBase). Sans base HRV ou sans 3 mesures dans la fenêtre, la règle d'origine s'applique seule (choix de l'assistant, à confirmer : sinon l'alerte se tairait pour toute donnée ancienne sans ln).
- Suivi : colonne « HRV 7 j » dans le tableau des cycles ; panneau « HRV du matin (ln RMSSD) » : points quotidiens, moyenne 7 jours (orange), plage de normalité (zone teintée, base ± 0,5 écart-type) sur 90 jours, état de la moyenne actuelle.
- Attention : trois conditions cumulées, l'alerte se déclenchera rarement (JUGEMENT). Falsifieur dans Programme_9_jours.md, section 5.
- Testé (tests/HrvCheck.java, 15 vérifications) : base (moyenne, écart-type, position), limite basse, alerte avec HRV basse, pas d'alerte avec HRV dans la plage, règle d'origine seule sans ln, base figée, ln7 sans mesure. SeqCheck, GuidedPhasesCheck, WarmupChronoCheck, NotifTextCheck rejoués OK. NON exécutés : les tests de parité avec l'ancien site (outils absents ici ; les données sans ln suivent l'ancienne règle) et l'affichage sur téléphone (courbe, tableau).

## Version 1.8 : pas journaliers et cercle de progression
- Onglet Suivi, panneau « Pas du jour » en tête : cercle de progression vers l'objectif de 7'000 pas, nombre de pas au centre, « objectif atteint ✓ » (cercle vert) au-delà, pas de la veille dessous.
- Source : capteur de pas du téléphone, autorisation « Activité physique » (bouton « Autoriser le comptage des pas » dans le panneau). Le capteur donne un total depuis le dernier redémarrage : le total du jour est la somme des différences entre relevés, faits à chaque ouverture de l'application et à minuit par une alarme inexacte (StepReceiver, reprogrammée au démarrage du téléphone, d'où la permission RECEIVE_BOOT_COMPLETED). Totaux par jour dans la sauvegarde, clé « steps ».
- Le tout premier relevé ne compte aucun pas (il pose seulement la base). Les pas faits avant l'autorisation ne sont donc pas comptés.
- Limites : seuls les pas faits avec le téléphone sur soi sont comptés ; après un redémarrage, le compteur repart de zéro et les pas sont rattachés au jour du relevé suivant ; alarme de minuit retardée : quelques pas passent au jour suivant ; écart possible avec une montre (NON VÉRIFIÉ).
- Testé (tests/StepsCheck.java, 21 vérifications) : différences entre relevés, redémarrage, premier relevé, cumul par jour, format 7'000, fraction du cercle, simulation d'une journée avec minuit et redémarrage. Compilation OK. NON testé : capteur réel, autorisation, alarme de minuit, cercle à l'écran, comportement sur ce téléphone (realme, Android 16 : certaines surcouches limitent les alarmes en arrière-plan).

## Version 1.9 : suivi des pas sur le cycle
- Suivi, sous « Pas du jour » : panneau « Pas sur le cycle » (visible si un plan existe et que le comptage des pas est autorisé). Un petit cercle par jour J1 à J9 du cycle : arc proportionnel aux pas, vert avec une coche quand les 7'000 pas sont atteints, jour courant en gras, jours futurs vides. En tête : « n/jours écoulés » objectifs atteints et moyenne des jours mesurés. Boutons « Cycle précédent » et « Cycle suivant » (cycle courant par défaut ; état gardé en mémoire seulement).
- Un jour sans mesure (0 pas) compte comme non atteint dans « n/jours écoulés » mais est exclu de la moyenne. Les jours avant l'activation du comptage (version 1.8) apparaissent donc à zéro.
- Lecture de l'assistant, à confirmer : « suivi sur le cycle » désigne le cycle de 9 jours du programme (ton exemple montrait 7 jours de la semaine).
- Testé (tests/StepsCheck.java, 27 vérifications) : jours atteints (7'000 exactement compte), moyenne des jours mesurés, cycle futur, aucun jour mesuré. Compilation OK. NON testé : l'affichage des cercles, de la coche et des boutons sur téléphone.

## Version 2.0 : textes d'aide masqués (ⓘ)
- Les textes explicatifs (règles de calcul, légendes de courbes, notes sur les charges, consignes de mesure, explications du compteur de pas) sont masqués par défaut. Une icône ⓘ apparaît en haut à droite de la carte concernée (ou sur une ligne à part quand il n'y a pas de titre) : un toucher déroule tous les textes d'aide de la carte, un second les replie. L'état ouvert est gardé tant que l'application reste ouverte.
- Profil, carte « Aide » : « Affichées » ou « Masquées ». Masquées : ni icône ni texte (le réglage lui-même reste dans le Profil pour revenir en arrière). Réglage stocké dans les préférences de l'application, pas dans la sauvegarde.
- Restent visibles volontairement : valeurs et statuts, erreurs et avertissements, consignes de sécurité (effort maximal, symptômes), « Estimation de forme, pas un avis médical », avertissement sur la sauvegarde (ne pas la déposer dans un dépôt public) et information sur le bouton de mise à jour (contact de github.com, aucune donnée de santé envoyée).
- Compilation OK, tests existants OK. NON testé : l'affichage de l'icône, le déroulé, le remplacement du titre par une ligne titre plus icône, le réglage Profil (aucun test possible ici hors téléphone).

## Version 2.1 : deuxième passe sur les textes
- Passent derrière l'ⓘ : les sous-titres de cartes (Macro-cycle suivant, Interruption, Maxes de force, Cardio, Test rampe, FC max, Sauvegarde et données, Minutes de cardio, Séances archivées), l'explication du macro-cycle, les consignes de la mesure du matin (4 puces fusionnées en un texte), la consigne de selle, la légende de la FC max du test, l'autorisation des pas, les explications des états vides (une courte phrase reste visible).
- Mentions « Estimation de forme, pas un avis médical » : retirées des écrans de résultat et de la FC max, remplacées par une seule ligne visible dans la carte « Pour démarrer » du Profil. Elle reste sur l'écran du fractionné (avec l'avertissement de symptômes), et l'avertissement de l'effort maximal est inchangé. Décision de l'assistant (JUGEMENT) : à annuler si tu veux la mention sur chaque écran.
- Retiré : la phrase sous le réglage d'aide du Profil.
- Compilation et tests existants OK. NON testé sur téléphone.

## Version 2.2 : détails des tuiles masqués
- Les tuiles (FC max, FC de repos, zones, VO2max estimée, etc.) gardent le libellé et la valeur ; leur ligne de détail passe derrière une petite icône ⓘ placée à droite du libellé, propre à chaque tuile. Réglage « Aide » du Profil inchangé : masqué, la tuile n'a ni icône ni détail.
- Le mot « estimation » et la formule d'Uth passent dans le détail ; le champ VO2max n'a plus de texte d'indication redondant avec son libellé.
- Un détail de tuile qui portait un état (« Aucune FC max enregistrée ») est lui aussi masqué : la valeur « — » signale l'absence. JUGEMENT, à annuler si gênant.
- Compilation OK. NON testé sur téléphone.

## Version 2.3 : une seule icône ⓘ par carte
- Les icônes par tuile (version 2.2) sont supprimées. Chaque carte n'a plus qu'une icône ⓘ, qui affiche ou masque d'un coup tous ses textes d'aide, y compris les détails des tuiles. L'état ouvert ou fermé est mémorisé par titre de carte tant que l'application reste ouverte.
- Mécanisme : les textes d'aide sont repérés dans la carte ; après la construction de l'écran, une passe donne son icône à chaque carte qui en contient (`Ui.sweep`). Les écrans sans cartes (mesure du matin, séance guidée) ont une icône en tête de page.
- Compilation OK. NON testé sur téléphone (cas à vérifier : cartes dont les tuiles sont ajoutées par un autre chemin que `Ui.add`, et mémorisation de l'état après un rafraîchissement).

## Version 2.4 : séance de force et de cardio en trois états
- **À faire** : résumé de la séance (séries prévues, échauffement replié pour la force ; description et zone cible pour le cardio) et deux boutons : « 🚀 Guidé » (« Reprendre » si le suivi est en cours) ou « ✍ Manuel ». « ↺ Recommencer » (avec confirmation) n'apparaît que si un suivi guidé de force est en cours ou terminé.
- **Modifier** (carte teintée) : champs de saisie avec les valeurs prévues en indication, notes, « ✔ Valider ». Valider garde les valeurs saisies et prend la valeur prévue pour les champs vides. Force : « ✕ » supprime une série, « ↺ » la rétablit.
- **Fait** : simple bilan (séries faites ou « supprimée », minutes, effort, FC mesurées, notes), sans champ. La bulle ✎ rouvre en mode Modifier.
- **Fin d'une séance guidée** (force ou cardio) : fenêtre « Valider la séance comme prévue ? ». Oui : séance faite. Non : ouverture en mode Modifier avec les valeurs prévues pré-remplies. La fenêtre s'affiche une fois par séance à l'affichage de l'onglet Séance (aussi quand la dernière série a été validée depuis la notification).
- **Règle de l'alerte** (Programme_9_jours.md mis à jour) : une série supprimée compte 0 rep faite. Écart de la séance = reps faites moins prévues sur la dernière série (dernière série supprimée : moins les reps prévues), moins les reps prévues de chaque autre série supprimée. Une séance non faite reste ignorée. Lecture de la phrase de l'utilisateur à confirmer.
- Testé (tests/SeriesSupprimeeCheck.java, 11 vérifications) : écart avec 0, 1, 2, 3 séries supprimées, rétablissement, conservation de la suppression à la validation, pré-remplissage sans valider, séance non faite ignorée. Compilation OK. NON testé sur téléphone : les trois états, la fenêtre, le bouton ✕, la bulle ✎, le cas de la dernière série validée depuis la notification.

## Version 2.5 : icône ✕ pour supprimer, Maxes de force allégés
- Tous les boutons « Supprimer » (séance mesurée, plan, charges ajoutées, FC max, séance guidée interrompue, entrées du Suivi) deviennent l'icône ✕. Les boutons à double appui gardent leur confirmation (le libellé change au premier appui).
- Profil, Maxes de force : les repères J1, J2… et la ligne « Référence de calcul » sous chaque mouvement sont supprimés.
- Compilation OK. NON testé sur téléphone.

## Version 2.6 : correction de l'icône ⓘ (doublon et texte invisible)
- Cause : dans « Pourcentages par cycle », le texte d'aide était rangé dans le corps replié (masqué) de la carte et recevait sa propre icône : deux icônes, et le texte restait caché tant que le corps n'était pas déplié.
- Règle désormais : seule une carte (ou le corps d'un écran) porte une icône ; un conteneur interne ne reçoit que le texte, et la carte qui le contient fournit l'icône. Le texte du 70 % est placé dans la carte, sous le corps.
- Même défaut corrigé ailleurs : le texte de l'alerte de surcharge (Suivi) était posé hors de toute carte, donc sans icône ; il est maintenant dans la carte « Cycles ». La note de la tuile « FC moyenne » d'une séance de cardio faite est retirée, car son icône aurait recouvert la bulle ✎.
- Vérifié par lecture du code : les 45 appels `ui.info` (parents : cartes, corps d'écran, un conteneur du Suivi) et les tuiles avec détail (aucune dans un corps replié).
- Compilation et tests existants OK. NON testé sur téléphone.

## Version 2.7 : temps dans la zone sur toute la séance guidée
- Avant : seules les phases avec une zone comptaient (intervalles du fractionné, allure calme du facile). Maintenant : toutes les mesures de FC après le décompte comptent, récupérations, échauffement et retour au calme compris, avec la zone de la séance (haute en fractionné, calme en facile). Le « sur … » de la tuile reste la durée prévue de la séance (hors décompte), même si la séance est arrêtée plus tôt (version 2.7.1).
- Les messages d'allure (« Ralentis », etc.) gardent la zone de chaque phase.
- Conséquence : le ratio baisse en fractionné (échauffement et retour au calme hors zone haute) et n'est comparable qu'entre séances de même type. Séances déjà enregistrées : inchangées (valeurs figées).
- Testé (GuidedPhasesCheck, 18 vérifications) : FC toujours dans la zone, fractionné et facile : tout compte, dénominateur = séance entière ; FC toujours hors zone : 0. NON testé sur une vraie séance.

## Version 2.7.1
- Correction : le « sur … » du temps dans la zone reste la durée prévue (50:00 pour un fractionné de 50 min), et non la durée mesurée. Test ajouté : séance arrêtée à 25 min, « sur 50:00 ». Séances déjà enregistrées : inchangées.

## Version 2.8 : une seule carte « Pas »
- « Pas du jour » et « Pas sur le cycle » fusionnées en une carte « Pas » : cercle du jour (plus petit, 150 dp au lieu de 200), puis une ligne « n/m jours à 7'000 pas · moyenne X pas », les 9 cercles du cycle, et une ligne de navigation « ◀ Cycle 5/3/1 · 18 déc. au 26 déc. ▶ ».
- Supprimés comme redondants : le sous-titre « Objectif 7'000 pas » (repris dans le cercle : « ✓ objectif 7'000 » ou « sur 7'000 »), la ligne « Hier : n pas » (visible dans le cercle de la veille), le grand « 1/3 » et sa phrase, les libellés « Cycle précédent / suivant », le second titre et sa date.
- Sans autorisation d'activité physique : la carte ne montre que le bouton d'autorisation, comme avant.
- Compilation OK. NON testé sur téléphone.

## Version 2.8.1
- Suivi, carte HRV : le titre devient « HRV du matin » ; la ligne « Base 3,59 ± 0,15 (allongé, 7 mesures) » passe derrière l'icône ⓘ, précédée de la précision « ln RMSSD ». Compilation OK, NON testé sur téléphone.

## Version 2.9 : croix rouge, une seule ligne, texte de courbe sous la courbe
- **Suppression** : plus aucun bouton. Une croix rouge ✕ sans cadre, centrée verticalement sur la ligne de l'élément (zone tactile 44 dp). Quand une confirmation existe (FC max, séance mesurée, plan, séance guidée interrompue), un premier appui affiche « Sûr ? » en rouge pendant 4 s, un second supprime. Même traitement pour la série de force (✕) ; son rétablissement (↺) est un glyphe gris sans cadre.
- **Une seule ligne** : `Ui.oneLine` (texte réduit jusqu'à 10 sp, puis « … ») appliqué aux lignes de la progression des maxes, de l'historique VO2max et FC max, aux séries de la séance de force (à faire, fait, édition) et aux lignes d'échauffement. Le tableau des phases d'une séance mesurée tient dans la largeur (1re colonne plus large, en-têtes « FC moy. », « FC max », unité dans l'aide) au lieu de défiler.
- **Courbe de séance mesurée** : le texte d'aide est placé juste sous la courbe, avant le tableau.
- Non traité (à demander) : lignes de la liste des séances mesurées, lignes du Plan, tableaux défilants du Suivi et du Profil, étiquettes des tuiles, boutons à libellé long (« Période précédente »).
- Compilation et tests existants OK. NON testé sur téléphone (rétrécissement du texte, zone tactile de la croix, confirmation « Sûr ? »).

## Version 2.9.1
- Toute croix ✕ de suppression demande maintenant une confirmation : un premier appui affiche « Supprimer ? » en rouge (4 s), un second appui, au moins 0,4 s plus tard, supprime. Concerne aussi les maxes, les entrées VO2max, les séries de force. Compilation OK, NON testé sur téléphone.

## Version 3.0 : progression des maxes en graphiques
- La liste datée (avec croix de suppression) est remplacée par un graphique par mouvement : titre sur une ligne « Squat · 120 kg (+10 kg depuis le 30 nov.) », puis des paliers (un point par changement de max) reliés, la valeur étant maintenue jusqu'à aujourd'hui. Axe horizontal commun à tous les mouvements (de la plus ancienne entrée à aujourd'hui), axe vertical propre à chaque mouvement.
- Plus aucune suppression possible dans cette carte : le journal se remplit seul (saisie du max dans le Profil, fin de macro-cycle, interruption longue). Un mouvement sans entrée n'a pas de graphique. L'aide ⓘ de la carte l'explique.
- Testé (tests/MaxChartCheck.java, 11 vérifications) : nombre de points et de courbes, prolongement à valeur constante, points dans le cadre, un seul palier, liste vide. NON testé : l'affichage sur téléphone (échelle, texte des axes).

## Version 3.1 : poids du matin, IMC et graphique
- **Saisie** : dès que la mesure de FC du matin est faite, une fenêtre « Poids du matin » propose de noter le poids (kg) ; « Pas aujourd'hui » l'écarte pour la journée. Si le poids n'est pas noté, la fenêtre revient à chaque réouverture de l'application. Poids accepté de 20 à 300 kg. Une pesée par jour, la dernière remplace la précédente.
- **Profil, carte « Corps »** : taille (cm, 100 à 250), poids visé (facultatif), poids d'aujourd'hui (correction), et import d'un historique collé (« 80,0; oct..01 2030 07:00 », une pesée par ligne ; mois abrégés français ; lignes sans date ignorées ; un jour déjà présent est remplacé).
- **Suivi, carte « Poids »** : dernier poids, IMC (si la taille est notée), période 30 j, 90 j, 1 an ou Tout, courbe avec points, moyenne 7 jours (orange) et ligne d'objectif. Aucun graphique de taille : la taille ne varie pas, elle n'est qu'un réglage.
- Données : état, clés `weights` {date: kg} et `body` {height, goal}. Aucune donnée personnelle dans le dépôt : l'historique s'importe depuis le téléphone.
- Testé (tests/WeightsCheck.java, 23 vérifications, données d'exemple fictives) : import des formats « oct..29 », « mars.03 », « janv..05 », « févr..01 », « déc..01 », lignes ignorées, un jour = une pesée, réimport sans doublon, IMC, garde-fous de taille et de poids, graphique. NON testé sur téléphone : fenêtre, graphique, import réel de ~125 lignes.

## Version 3.1.1
- Carte « Poids » alignée sur la FC de repos : même cadre de graphique (mêmes dimensions et même axe horizontal daté), mêmes réglages de période (30 j, 90 j, 1 an, Tout, période précédente et suivante) et même ligne « Du … au … · n pesées · moyenne ». La période est partagée : la changer dans une carte la change dans l'autre (rendu complet de l'écran). Moyenne 7 jours coupée après plus de 7 jours sans pesée. Compilation et WeightsCheck OK, NON testé sur téléphone.

## Version 3.2 : résultat centré et écran de sommeil
- **Résultat de la mesure du matin** : tous les éléments sont centrés, horizontalement et verticalement (la page remplit l'écran).
- **Sommeil** : après « Enregistrer » (si aucun sommeil n'est déjà noté ce jour-là), un nouvel écran propose deux horloges, « Coucher » (bleu) et « Réveil » (orange). Sous chacune, l'heure en chiffres : on peut taper les heures et les minutes, ou tourner la petite aiguille (heures, un cran = 1 h, de 0 à 23) et la grande (minutes, un cran = 1 min, sans changer l'heure). Un toucher près du centre prend l'aiguille des heures, plus loin celle des minutes. La durée s'affiche en dessous (passage de minuit géré). « Enregistrer » écrit la durée dans « Sommeil (heures) » du jour et garde coucher et réveil ; « Passer » n'enregistre rien.
- Valeurs de départ : dernier coucher et dernier réveil notés, sinon 23:00 et 07:00.
- Ensuite, la fenêtre « Poids du matin » apparaît au retour sur l'écran principal.
- Testé (tests/SleepCheck.java, 28 vérifications, données fictives) : durée avec passage de minuit, formats, rotation des deux aiguilles (pas, sens, bouclage 23 h vers 02 h), enregistrement, valeurs de départ. Compilation OK. NON testé sur téléphone : dessin des horloges, geste au doigt, champs numériques synchronisés, centrage.

## Version 3.2.1 : le « sur » du temps dans la zone
- Correction : le « sur … » de la tuile « Temps dans la zone » est la durée prévue des seules phases qui ont une zone : 30:00 pour un cardio facile de 40 min (5 min d'échauffement et 5 min de retour au calme exclues), 16:00 pour un fractionné (4 intervalles de 4 min). La version 2.7.1 avait mis la durée totale de la séance par erreur de lecture de « le sur doit rester le temps prévu ».
- Le numérateur compte toujours toutes les mesures de la séance dans la zone (version 2.7). Il peut donc dépasser le « sur » (exemple : 30:26 sur 30:00). Valeur non plafonnée.
- Séances déjà enregistrées : inchangées. Un brouillon de séance en cours créé avant cette version garde l'ancien calcul.
- Testé (GuidedPhasesCheck, 20 vérifications) : facile 45 min, sur 35:00 ; fractionné, sur 16:00 ; arrêt à 25 min, toujours sur 16:00. NON testé sur une vraie séance.

## Version 3.3 : carte « Réveil » retirée, graphique du sommeil
- Onglet Séance : la carte « Réveil du … » est supprimée (FC de repos du jour, champ « Sommeil (heures) », bouton « Mesurer avec la ceinture », ligne HRV).
- Suivi : nouvelle carte « Sommeil » : une barre par nuit (heures, notée au jour du réveil), moyenne des 7 dernières nuits (coupée après plus de 7 jours sans nuit), ligne « Du … au … · n nuits · moyenne 7 h 30 ». Mêmes réglages de période que la FC de repos et le poids (30 j, 90 j, 1 an, Tout, précédente, suivante).
- Conséquences : plus de saisie manuelle du sommeil ni de bouton de mesure manuelle ; la mesure du matin s'ouvre toujours seule à l'ouverture de l'application tant qu'elle manque, et le sommeil se note à l'écran qui la suit. Les nuits déjà saisies à la main restent affichées.
- Testé (SleepCheck, 32 vérifications) : barres, moyenne coupée, cadre, liste vide. Compilation OK. NON testé sur téléphone.

## Version 3.4 : enchaînement du matin
- Trois cartes de même style se suivent à l'ouverture de l'application : FC de repos, poids du matin, sommeil. La fenêtre « Poids du matin » disparaît au profit d'un écran dans le style de celui du sommeil.
- Chaque carte est indépendante : poids et sommeil sont proposés même si la FC de repos est enregistrée, écartée ou absente, à toute heure.
- Chaque carte a « Enregistrer » et « Pas aujourd'hui » (mémorisé jusqu'au lendemain, application fermée comprise). Sans l'un ni l'autre, la carte revient au prochain lancement de l'application. Le retour arrière ferme l'enchaînement jusqu'au prochain lancement.
- Le bouton « Passer » du sommeil devient « Pas aujourd'hui » ; « Pas de mesure aujourd'hui » devient « Pas aujourd'hui ».
- Le sommeil est noté à la date du jour, plus à celle de la mesure de FC.
- Testé (MorningChainCheck, 13 vérifications ; SleepCheck 32 et WeightsCheck 23 toujours OK) : choix des cartes à présenter selon l'état du jour. Compilation OK. NON testé sur téléphone : affichage, saisie du poids, enchaînement réel des écrans.

## Version 3.5 : cartes Force et Cardio du jour, avec plages d'heures
- À la suite des trois cartes du matin, la carte Force (toujours en premier) puis la carte Cardio du jour apparaissent à l'ouverture de l'application, si c'est un jour de séance, si la séance n'est pas faite, si « Pas aujourd'hui » n'a pas été touché et si l'heure est dans la plage de la carte.
- Chaque carte propose « Guidé », « Manuel » et « Pas aujourd'hui ». Guidé lance le suivi guidé, Manuel ouvre la saisie dans l'onglet Séance.
- Profil, carte « Heures des séances » : plage de début et de fin pour la force et pour le cardio (HH:mm, au moins 30 min). Valeurs de départ : force 17:00 à 20:00, cardio 18:00 à 21:00 (choix de l'assistant).
- Ajustement automatique : l'heure de validation de chaque séance du jour est mémorisée ; dès 3 validations, la plage devient la médiane de ces heures, plus ou moins 1 h. Un réglage manuel arrête l'ajustement pour cette carte ; le bouton « Rétablir l'ajustement automatique » le relance.
- Limites : sans notification, la carte n'apparaît que si l'application est ouverte dans sa plage. Après le choix Guidé ou Manuel, les cartes suivantes (le cardio après la force) ne réapparaissent qu'au prochain lancement de l'application. Les heures mémorisées sont dans la sauvegarde (clé « slots »).
- Testé (MorningChainCheck, 49 vérifications ; SleepCheck 32, WeightsCheck 23, GuidedPhasesCheck 20, SeriesSupprimeeCheck 11 OK) : choix des cartes selon l'heure et l'état, mémorisation des heures, ajustement, réglage manuel, relecture du fichier. Compilation OK. NON testé sur téléphone : affichage des cartes, lancement du suivi guidé depuis une carte, saisie des heures dans le Profil.

## Version 3.6 : navigation cycle et jour de l'onglet Séance
- Les deux listes déroulantes (cycle, jour) sont remplacées par des flèches ◀ ▶ de part et d'autre du nom du cycle, la date en dessous, et une frise de 9 pastilles J1 à J9 : pastille pleine orange = jour affiché, point orange sous une pastille = aujourd'hui (dans le cycle affiché). Un toucher sur une pastille ouvre ce jour ; les flèches changent de cycle en gardant le même numéro de jour.
- Le bouton « Aujourd'hui » n'apparaît plus que si le jour affiché n'est pas aujourd'hui.
- Compilation OK. NON testé sur téléphone : largeur des 9 pastilles, lisibilité du point, toucher des flèches. Aucune règle d'entraînement modifiée.

## Version 3.6.1 : espace entre les tuiles du cardio
- Correction : les tuiles « FC moyenne », « FC max de la séance » et « Temps dans la zone » d'une séance de cardio (états Fait et Modifier) étaient collées. Elles reçoivent le même espacement que les autres éléments des cartes. Compilation OK. NON testé sur téléphone.

## Version 3.6.2 : détail du cardio masqué
- Le texte de description du cardio (échauffement, intervalles, allure, bpm) de l'état « À faire » est masqué par défaut et s'affiche avec l'icône ⓘ de la carte, comme les autres textes d'aide. Compilation OK. NON testé sur téléphone.

## Version 3.7 : le sommeil en premier
- Ordre des cartes du matin : sommeil, FC de repos, poids (puis force et cardio dans leur plage d'heures).
- Une erreur dans l'enchaînement n'est plus silencieuse : l'écran affiche « Erreur dans l'enchaînement du matin » avec le message, à me signaler.
- CAUSE NON TROUVÉE : le 24 décembre, après « Pas aujourd'hui » sur le poids, la carte de sommeil ne s'est pas affichée. Le calcul des cartes à présenter, rejoué sur une sauvegarde réelle (ancienne, avec sommeil, FC et plan) donne bien « sommeil » après FC et poids passés. Hypothèses : durée de sommeil déjà présente pour le jour, ou erreur d'affichage de l'écran de sommeil (le message ci-dessus la montrera).
- Testé (MorningChainCheck, 49 vérifications). Compilation OK. NON testé sur téléphone.

## Version 4.0 : types de cardio et FC max par type (étape 1 sur 3)
- Séance de cardio : boutons « Vélo, Rameur, Course, Natation » sur la carte de l'onglet Séance et sur la carte du jour (écran du matin). Le dernier choix est proposé par défaut, le vélo au départ. Titres et séances mesurées portent le type (« Course fractionnée »).
- FC max par type : la zone d'une séance utilise la FC max de son type. Sans FC max mesurée pour ce type, moyenne des FC max mesurées des autres types, affichée « ≈ » et marquée estimation ; sans aucune mesure, pas de zone.
- Profil : carte « FC max par type » (une ligne par type, saisie avec choix du type, historique avec type) ; carte « Cardio » avec un choix « Zones et FC max pour ». Les FC max déjà saisies, sans type, comptent pour le vélo.
- Natation : pas de séance guidée (la ceinture Bluetooth ne transmet pas dans l'eau), saisie manuelle seulement.
- Séance guidée : le type est transmis ; le maximum atteint se propose comme FC max du type de la séance.
- Pas encore là (étapes 2 et 3) : choix du type pour le test de FC max, test de navette 30-15 IFT pour la course, progression du volume par macro-cycle.
- Testé (SportsCheck, 39 vérifications ; MorningChainCheck 49, GuidedPhasesCheck 20, SeriesSupprimeeCheck 11, SleepCheck 32, WeightsCheck 23, StepsCheck 27, HrvCheck 15 OK) : FC max par type, moyenne de repli, zones, libellés, relecture du fichier, propositions de FC max. Compilation OK. NON testé sur téléphone : boutons de type, carte Profil, séance guidée en course ou au rameur.

## Version 4.0.1 : titre de la mesure de FC de repos
- L'écran de départ de la mesure du matin s'intitule « Mesure de FC de repos » au lieu de « Bonjour », puisqu'il n'est plus le premier écran du matin. Compilation OK. NON testé sur téléphone.

## Version 4.0.2 : boutons de type de cardio sur une ligne
- Les quatre boutons Vélo, Rameur, Course, Natation tiennent chacun sur une seule ligne (texte réduit si besoin, marges latérales réduites). Compilation OK. NON testé sur téléphone.

## Version 4.0.3 : mesure manuelle de la FC de repos
- Écran « Mesure de FC de repos » : nouveau bouton « Mesure manuelle (1 min) ». Choix allongé ou assis, bouton Démarrer, minuteur de 1 min avec cercle (écran allumé, vibration à la fin), puis saisie du nombre de battements comptés (entier de 30 à 150) et Enregistrer. Même effet qu'une mesure à la ceinture pour la FC de repos du jour, la base et l'alerte de surcharge ; la carte ne revient plus ensuite.
- Pas de HRV pour une mesure manuelle : le repère HRV sur 7 jours ne compte que les mesures à la ceinture. La FC moyenne sur 7 jours compte toutes les mesures.
- Testé (ManualHrCheck, 23 vérifications ; MorningChainCheck 49, SleepCheck 32, HrvCheck 15 OK) : validation de la saisie, enregistrement, relecture du fichier, repère sur 7 jours, carte absente après enregistrement. Compilation OK. NON testé sur téléphone : écrans, minuteur, vibration.

## Version 4.0.4 : icône de l'application
- Nouvelle icône (choix B de l'utilisateur) : un haltère dont la barre est un tracé de pouls, avec des disques qui grossissent de gauche à droite. Couleurs de l'application : fond sombre (#151D25), disques dans les oranges de la force, pouls dans le bleu du cardio. Icône adaptative Android (fond, premier plan, version monochrome pour les icônes thématiques d'Android 13 et plus), dessinée en vecteur, sans fichier image.
- Dessin original, sans recherche d'antériorité (NON VÉRIFIÉ). Compilation Java OK ; les ressources (XML) sont vérifiées bien formées mais n'ont pas pu être compilées ici (pas d'outil Android) : le build GitHub Actions en est le premier test. NON testé sur téléphone : rendu de l'icône.

## Version 4.1 : chemin du macro-cycle (onglet Plan)
- L'onglet Plan montre chaque cycle de 9 jours comme un chemin sinueux de 9 nœuds (style parcours d'apprentissage), à la place des tuiles. Toucher un nœud le sélectionne : la fiche du jour (charges, zones) s'affiche en haut ; toucher la fiche ouvre la séance dans l'onglet Séance. À l'ouverture, le jour sélectionné est aujourd'hui.
- Icônes dessinées en code selon le travail du jour : squat, développé militaire, tractions, soulevé de terre, rowing, développé couché ; pour le cardio : vélo, rameur, course, natation (selon le type de la séance) ; lune pour un jour de repos. Un jour avec force et cardio montre l'icône de force avec une pastille du type de cardio.
- États : fait (vert, coche), à faire aujourd'hui (anneau orange), partiel (force ou cardio fait, pas les deux), manqué (gris neutre, jamais rouge), futur (contour). Une pastille ambre signale un cardio adapté par une interruption. Le trait entre deux nœuds est vert quand le jour est fait.
- Aucune donnée nouvelle : tout vient du plan et des séances déjà enregistrées. Pas de série quotidienne ni de points.
- Le programme standard n'a aucun jour sans travail (force ou cardio chaque jour) : le nœud de repos (lune) n'apparaît que si le plan est modifié.
- Testé (PlanPathCheck, 29 vérifications ; MorningChainCheck 49, SportsCheck 39, SeriesSupprimeeCheck 11, GuidedPhasesCheck 20, ManualHrCheck 23 OK) : nœuds, états, sélection par défaut. Les icônes ont été dessinées avec un simulateur de dessin sur ordinateur et relues en image. Compilation OK. NON testé sur téléphone : rendu du chemin, toucher, défilement, thème clair.

## Version 4.1.1 : fenêtre de détails et force/cardio distingués
- Toucher un nœud du chemin ouvre une fenêtre : titre (jour, date, cycle), état de la force et du cardio séparément (faite, à faire aujourd'hui, à venir, non faite), puis charges et zones. Boutons « Ouvrir la séance » et « Fermer ». La fiche qui était en haut de l'onglet est retirée.
- Jour avec force et cardio : l'icône de force est verte si la force est faite, orange si elle est à faire, grise si elle est manquée ; une coche en haut à droite marque la force faite. La pastille du cardio est verte si le cardio est fait, bleue s'il est à faire, grise s'il est manqué.
- Testé : compilation OK, PlanPathCheck 29 OK. NON testé sur téléphone : fenêtre, couleurs des deux parties.

## Version 4.1.2 : icônes de force redessinées
- Squat, soulevé de terre, rowing et développé couché sont dessinés de profil, avec la barre vue par le bout (un disque) : plus de barre de face avec un personnage de profil. Squat : disque sur le haut du dos, bras fléchi vers l'avant. Rowing : buste penché, genoux pliés vers l'avant, barre (disque) sous la poitrine au lieu d'un haltère. Développé couché : personnage allongé, bras tendus, disque au-dessus de la poitrine.
- Relus en image avec un simulateur de dessin sur ordinateur (pas sur téléphone). Le squat reste l'icône la plus chargée à petite taille (JUGEMENT). Compilation OK.

## Version 4.1.3 : fenêtre du chemin aux couleurs de l'application
- La fenêtre de détails d'un jour utilise le fond de carte, le texte et les boutons du thème de l'application (clair ou sombre), à la place de la fenêtre système blanche. Nouveau composant `Ui.sheet`, réutilisable. Les autres fenêtres de confirmation gardent le style système pour l'instant.
- Compilation OK. NON testé sur téléphone : rendu en thème sombre et clair.

## Version 4.1.4 : toutes les fenêtres aux couleurs de l'application
- Les deux fenêtres de question (« Remplacer les données ? » à l'import, « Valider la séance comme prévue ? » à la fin d'une séance guidée) utilisent le même style que la fenêtre du chemin (`Ui.confirm`). Le calendrier de choix de date suit le thème clair ou sombre de l'application (style système, sans couleurs personnalisées : l'accent du calendrier reste celui d'Android).
- Compilation OK. NON testé sur téléphone.

## Version 4.2 : plusieurs profils
- Nouvelle carte « Profils » dans le Profil : liste des profils (● = actif), « Basculer », suppression (✕ avec confirmation, jamais le profil principal ni l'actif), création par nom (« Créer et basculer »), et « Réinitialiser ce profil à zéro » (deux appuis). Huit profils au plus.
- Chaque profil a son fichier de données, ses préférences (ceinture mémorisée, type de cardio, « Pas aujourd'hui », suivi de force, chrono, relevé de pas) et son brouillon de séance. Le profil principal garde les noms d'origine (`carnet9j.json`, `carnet-app`, `gs-draft.json`) : tes données actuelles ne sont ni déplacées ni copiées.
- Réinitialiser efface fichier, copie précédente, brouillon et préférences du profil actif, et garde une copie du fichier (`carnet9j.json.avant-reset`, espace privé de l'application, remplacée à la réinitialisation suivante) : annulable à la main seulement par un import de sauvegarde, pas depuis l'application. Après une réinitialisation, l'application repart comme au premier lancement.
- Hors du profil principal, la ligne d'état en haut commence par « Profil : nom ».
- Basculer ou réinitialiser est refusé pendant une séance guidée en cours ou préparée. Les pas du téléphone sont comptés dans le profil actif seulement. Aucune protection entre profils (pas de code). Sauvegarde et import concernent le profil actif.
- Aucun envoi réseau, tout reste dans l'espace privé de l'application.
- Testé (ProfilesCheck, 33 vérifications : noms de fichiers, identifiants, noms, copie de sécurité et effacement dans un dossier temporaire ; PlanPathCheck 29, MorningChainCheck 49, SportsCheck 39, StepsCheck 27, SleepCheck 32, WeightsCheck 23, SeriesSupprimeeCheck 11, GuidedPhasesCheck 20, ManualHrCheck 23 OK). Compilation OK. NON testé sur téléphone : bascule, réinitialisation, écrans après bascule (l'état affiché est remis à zéro à la main, un oubli est possible), rendez-vous du relevé de minuit après bascule.

## Version 5.0 : modèle de programme (fondation, aucun changement visible)
- Les règles du 5/3/1 (9 jours, J1 à J9, les 4 cycles, le cardio, les exercices par jour, la série de référence de l'alerte de surcharge, les règles de pause) ne sont plus écrites dans le code mais lues dans une définition JSON de programme (`Programs.JSON_531`, classe `Program`). Un plan sans champ `program` utilise le 5/3/1 : tes données existantes ne changent pas et aucun champ n'est ajouté à ton fichier.
- Vocabulaire : micro-cycle = un cycle (9 jours), méso-cycle = enchaînement de micro-cycles (les 36 jours), macro-cycle = suite de méso-cycles avec progression. Les textes « macro-cycle » de l'application disent désormais « méso-cycle ».
- Les écrans qui supposaient 9 jours (chemin du Plan, cercles de pas du Suivi) suivent la longueur du programme.
- Un programme personnalisé peut être lu depuis la clé `programs` de l'état (invalide : repli sur le 5/3/1). Pas encore d'écran pour en choisir ou en créer : étapes 2 (programme senior) et 3 (éditeur).
- Testé : GoldenDump (photographie des règles sur données fictives : positions par date, prescriptions, cardio, statistiques, alertes, bases, plans de pause, chemin, chaîne du matin, nouveaux maxes, état complet) identique entre l'ancien et le nouveau code, à l'exception des libellés renommés « méso-cycle » et de l'heure des créneaux (dépend de l'horloge). ProgramCheck 31 vérifications (programme intégré, programme de 7 jours, replis, validations). Toutes les autres vérifications existantes OK. Compilation OK. NON testé sur téléphone.

## Version 5.1 : fondations du programme senior (aucun changement visible)
- `Exercises` : bibliothèque de 19 exercices au poids du corps (lever de chaise, demi-squat, élévation sur pointes, pompes au mur, stations d'équilibre, marches, mobilité, tirage, gainage…), 1 à 3 niveaux chacun, dose, explication. Inspirés du guide Otago (UNC, avril 2024) ; pompes au mur, tirage et gainage sont hors Otago (JUGEMENT).
- `Programs.JSON_SENIOR` : programme « Senior : force et équilibre », semaine de 7 jours calée du lundi au dimanche (séance A le lundi, B le mercredi, C le vendredi, marche les autres jours), méso-cycle de 4 semaines (JUGEMENT). `Program` sait lire séances, exercices et validité.
- `Senior` : prochain lundi pour le démarrage, pauses arrondies à 7 jours, niveaux par exercice (1 à 3), suggestion de progression : 2 notations « facile » d'affilée pour monter, 2 « dur » d'affilée pour redescendre (JUGEMENT, à revoir après 4 semaines).
- Pas encore branché à l'interface : aucun écran ne permet encore de choisir ce programme ni de faire la séance (étapes 2b et 2c).
- Testé : SeniorCheck 97 vérifications (bibliothèque, programme, dates, niveaux, suggestion), ProgramCheck 31, PlanPathCheck 29, MorningChainCheck 49, SportsCheck 39, ProfilesCheck 33 OK ; le calcul du 5/3/1 est inchangé (GoldenDump, seuls les libellés renommés en 5.0 diffèrent). Compilation OK. NON testé sur téléphone.

## Version 5.2 : programme senior utilisable
- Plan : choix du programme à l'initialisation (« 5/3/1 force et cardio » ou « Senior : force et équilibre »). Le plan senior démarre le premier lundi à partir de la date choisie : séance A le lundi, B le mercredi, C le vendredi, marche les autres jours. Méso-cycle de 4 semaines (JUGEMENT). Le 5/3/1 n'écrit toujours pas de champ « program » dans le plan : tes données ne changent pas.
- Séance : aperçu des exercices, puis un exercice par écran (nom, dose, niveau, explication, « Plus facile » / « Plus difficile », « Fait » ou « Passer »), puis notation de l'effort (Facile, Juste bien, Difficile). Après 2 séances identiques notées « facile » (ou « difficile »), l'application propose de monter (ou redescendre) d'un niveau les exercices de la séance ; tu confirmes ou tu refuses. Les réponses sont comptées (clé `senior.stats`) pour vérifier la règle : plus d'une suggestion sur deux refusée après 4 semaines = règle à revoir.
- Chemin du Plan : icônes de séance A (chaise), B (équilibre), C (haltère) ; jours de marche sans séance. Détail d'un jour : état de la séance.
- Interruption : décalage de semaines entières (pour garder les séances aux mêmes jours de la semaine) ou nouveau méso-cycle dès la semaine 1, sans réduction de maxes.
- Méso-cycle suivant : sans augmentation de maxes, niveaux conservés.
- Profil : les maxes de force et les charges prévues sont masqués pour un profil senior. Nouvelle carte « Affichage » : taille du texte du profil (Normal, Grand, Très grand : 1,0, 1,25, 1,5, JUGEMENT). Les gros chiffres des écrans de mesure et de séance guidée gardent leur taille.
- Questionnaire de santé : bouton qui ouvre le formulaire officiel PAR-Q+ (eparmedx.com) dans le navigateur. Information seule, rien n'est bloqué, aucune donnée envoyée par l'application.
- Suivi et rapport : les séances senior apparaissent dans les résumés (exercices faits, effort).
- Pas encore fait : carte de séance dans l'enchaînement du matin, rappels de séance senior, graphique de progression des niveaux.
- Testé : SeniorFlowCheck 46 (création sur un lundi, journal, chemin, suggestion, pause, méso suivant, relecture JSON), SeniorCheck 97, ProgramCheck 31 et tous les tests précédents OK ; GoldenDump identique (hors horloge des créneaux). Icônes vérifiées par rendu. Compilation OK. NON testé sur téléphone : écran de séance, choix du programme, taille du texte (recréation de l'écran), débordements en « Très grand », ouverture du navigateur.

## Version 5.3 : choix de l'entraînement simplifié, cardio en tuiles
- Plan sans entraînement : deux encadrés illustrés (fond en dégradé, pictogrammes dessinés en code, pas de photo) : « Force et cardio » (5/3/1) et « Senior ». Un appui choisit l'entraînement (coche verte), puis date de début et « Initialiser le plan ». Rien n'est présélectionné. Les textes explicatifs, l'avertissement sur les maxes manquants et les panneaux de réglage ont disparu de cet écran ; le bouton du questionnaire PAR-Q+ (facultatif) reste pour le senior.
- « Pourcentages par cycle » est supprimé : les pourcentages du 5/3/1 sont ceux du programme (section 2 de Programme_9_jours.md), non modifiables dans l'application. Les valeurs déjà enregistrées dans un fichier existant restent lues telles quelles.
- « Cardio par jour » : affiché seulement quand un plan existe et que son programme contient du cardio (donc pas pour le senior). Une tuile par jour du cycle (Repos, Facile, Fractionné avec la durée), avec le mouvement de force du jour. Appui long puis glisser sur un autre jour : les deux jours s'échangent (un jour libre reçoit la séance). Toucher une tuile ouvre une fenêtre pour changer son type et sa durée. Un plan par type de cycle (cycles 5, 3, 5/3/1, et récupération).
- Cartes du matin (sommeil, FC de repos, poids, force, cardio) : plus aucune avant qu'un plan (donc un entraînement) existe.
- Testé : CardioSwapCheck 21 (échange, total de 305 min conservé, plan de récupération indépendant, JSON), MorningChainCheck 50 (nouveau cas : données sans plan, aucune carte ; les autres cas partent maintenant d'un plan initialisé), SeniorFlowCheck 46, SeniorCheck 97, tous les autres tests OK ; GoldenDump identique. Compilation OK. NON testé sur téléphone : rendu des encadrés illustrés, glisser-déposer (appui long, surbrillance, défilement pendant le glisser), fenêtre d'édition d'une tuile.

## Version 5.3.1 : mode senior plus grand, moins de texte
- Écran de séance senior : textes plus grands (nom de l'exercice 36, dose 28, niveau 24) et beaucoup moins de texte : plus de sous-titres ni de paragraphes. L'explication de l'exercice et le rappel de sécurité sont derrière l'icône ⓘ. Boutons géants (« Fait ✓ », « Passer », « − Plus facile », « + Plus dur », Facile, Juste bien, Difficile). Jour de marche : deux lignes et un bouton.
- Question de suggestion de niveau raccourcie. Encadrés de choix du programme : titre 28, texte 18 et phrases plus courtes.
- Un plan senior créé sans réglage de taille préalable passe le texte du profil en « Grand » (1,25) ; modifiable dans Profil > Affichage.
- Les libellés du chemin du Plan et les cercles de pas suivent la taille du texte du profil.
- Testé : tests senior, chemin, matin et cardio OK (la logique n'a pas changé). Compilation OK. NON testé sur téléphone : tailles réelles, débordement des boutons côte à côte « − Plus facile » et « + Plus dur » en « Très grand ».

## Version 5.3.2 : correctif de l'écran Profil avec un plan senior
- Bug : avec un plan senior, l'écran Profil affichait « Erreur d'affichage » (NullPointerException) et bloquait l'accès à « Mise à jour ». Cause : l'aperçu « Charges prévues » lisait les séries du 5/3/1, absentes pour le senior.
- Correction : aucun aperçu de charges pour le senior ; boucles protégées contre les listes absentes ; l'aperçu, secondaire, ne peut plus empêcher l'affichage du Profil (mise à jour, sauvegarde).
- Test ajouté (SeniorFlowCheck, 49 vérifications) : passage de contrôle sur un profil senior (statistiques de cycle, alertes, base, rapport, résumé, enchaînement du matin, pauses, chemin, prescriptions, JSON). Il n'a pas pu reproduire l'erreur d'origine, car elle venait d'un code d'écran Android que je ne peux pas exécuter ici ; la correction est vérifiée par relecture et compilation. NON testé sur téléphone.
- Pour installer : « Vérifier les mises à jour » est dans le Profil, qui s'affichait mal ; si la mise à jour intégrée reste inaccessible, installe l'APK de la Release `build-70` sur GitHub à la main.

## Version 5.3.3 : séance senior en plein écran, pastilles d'avancement
- Pendant les exercices et la notation, l'écran de séance masque le bandeau des jours et la section prend toute la hauteur de l'écran : pastilles en haut, nom, dose et niveau centrés, boutons en bas (colonne centrée de 560 dp au plus sur tablette).
- Les pastilles d'avancement (les mêmes que celles de la séance guidée de cardio) remplacent « 1 sur 5 » : plein = exercice passé, anneau = exercice en cours, gris = à venir. Toucher une pastille passée y revient. Elles sont 1,7 fois plus grandes qu'en cardio, 2,6 fois sur tablette.
- Tablette (plus petite largeur d'au moins 600 dp, JUGEMENT) : textes et boutons de la séance agrandis de 50 %.
- « ✕ Arrêter » au premier exercice (retour à l'aperçu) ; « ◀ Précédent » ensuite.
- NON testé sur téléphone ni tablette : hauteur pleine écran (calculée d'après la zone de défilement), taille des pastilles, centrage. Compilation OK, logique inchangée (tests senior OK).

## Version 5.3.4 : séance senior sans défilement
- Capture d'une tablette en paysage : la section débordait de l'écran (bouton « Fait » coupé). Corrections :
  - Pendant les exercices et la notation, le titre PALIER et la barre d'onglets sont masqués : la séance a tout l'écran. Retour par « ✕ » (vers l'aperçu de la séance) ; les onglets reviennent à la fin.
  - L'échelle de la séance s'adapte à la hauteur disponible : agrandie sur tablette (jusqu'à 1,5), réduite si l'écran est court (jusqu'à 0,75), d'après 470 dp de contenu à l'échelle 1 (JUGEMENT, estimation).
  - Bas de l'écran : « Fait ✓ » puis une seule ligne « ◀ », « Passer », « ✕ » (au lieu de trois boutons empilés).
- NON testé : le calcul de l'échelle a été fait sans l'appareil ; si ça déborde encore ou si c'est trop petit, envoie une nouvelle capture.

## Version 5.3.5 : sections du Profil et du Suivi selon l'entraînement
- Chaque programme déclare les données dont il a besoin (champ `needs` : force, cardio, hr, weight, sleep, steps ; absent = tout). Senior : FC de repos, poids, sommeil et pas, sans force ni cardio. Choix de l'utilisateur (option A du 29 décembre 2026) : le senior garde la FC de repos et la HRV.
- Profil, entraînement senior : plus de « Maxes de force », « Charges prévues », « Heures des séances », « Cardio » (FC max, VO2max, zones), « Test rampe » ni « FC max par type ». Le « Pour démarrer » propose seulement les mesures de FC de repos.
- Suivi, entraînement senior : plus d'alerte de surcharge, de tableau « Cycles », de « Minutes de cardio par cycle », de « Séances mesurées », de « Progression des maxes », ni du seuil d'alerte de la FC de repos. Restent : poids, sommeil, HRV, FC de repos au réveil, interruptions, séances archivées, et les pas.
- Pas : masqués sur tablette pour le senior (demande de l'utilisateur : on ne porte pas une tablette ; tablette = plus petite largeur d'écran d'au moins 600 dp, JUGEMENT). Le 5/3/1 garde les pas partout.
- Le 5/3/1 est inchangé (tout est affiché). Testé : SeniorCheck 105 (besoins par programme), SeniorFlowCheck 49, autres tests OK, GoldenDump identique. NON testé sur téléphone ni tablette.

## Version 6.0 : programme de saxophone (reprise en trois macro-cycles)
- Nouveau programme intégré « Saxophone » (type `music`), choisi au démarrage d'un plan, comme le 5/3/1 et le senior. Trois macro-cycles de huit semaines (Reconstruire, Technique et son, Répertoire et jeu), chacun de deux méso-cycles de quatre semaines (semaine 4 allégée). Le macro et le méso en cours se déduisent du nombre de plans « sax » archivés : « Archiver et démarrer le suivant » fait avancer d'un méso-cycle (six plans en tout, puis le dernier se répète).
- Cinq séances par semaine (J1 A, J2 B, J4 C, J5 B, J6 C ; repos J3 et J7) : A Son et souffle, B Gammes et arpèges, C Rythme et morceaux. Les blocs de chaque séance et leurs minutes (de 20 à 45 minutes la séance) viennent de `Music.java` ; la somme des blocs égale toujours la durée de la semaine. Contenu et durées : JUGEMENT, sans étude chiffrée.
- Écran de séance : un bloc par écran avec minuteur (bip à la fin), consignes, métronome (tampon d'un temps rejoué en boucle, sans permission), portée dessinée quand le bloc en a une, état des lèvres en fin de séance (deux séances « fatiguées » de suite : conseil de raccourcir). Le journal garde macro, méso, semaine et minutes prévues.
- Portées dessinées en code (`Notation.java`, `StaffRender.java`, `StaffView.java`) : sons longs, harmoniques, notes répétées (croches, doubles croches), gammes majeures et mineures, arpèges de triade et de septième, blues, deux airs du domaine public (Ode à la joie, Au clair de la lune, notes saisies à la main : à comparer avec une partition officielle). Hauteurs écrites en clé de sol, étendue si♭3 à fa6 ; l'alto, le ténor et le soprano lisent les mêmes notes. Pas de chiffrage de mesure dessiné.
- Partitions de morceaux : l'application ne fournit aucune partition protégée. Tu importes tes propres PDF ou images (bouton « Importer une partition » dans les blocs Morceau, Relevé, Jeu avec accompagnement, Air simple). Le fichier est copié dans l'espace privé de l'application (dossier par profil), affiché par l'outil PDF d'Android, jamais envoyé ailleurs, jamais dans le dépôt. Seuls les noms figurent dans la sauvegarde JSON (clé `music`), pas les fichiers : après une réinstallation, réimporte-les.
- Programme sans donnée de santé (`needs` vide) : pas de cartes du matin (sommeil, FC de repos, poids), pas de sections force, cardio ni pas dans le Profil et le Suivi. Limite connue : un profil n'a qu'un plan à la fois. Pour faire du 5/3/1 et du saxophone en même temps, crée un second profil (les données de santé sont alors séparées).
- Testé : MusicCheck 456 (gammes, armures, étendue, mesures, altérations, durées de chaque séance des 24 semaines), MusicFlowCheck 49 (création, journal, conseil, partitions, six méso-cycles, chemin, sans cartes du matin, 5/3/1 inchangé), SeniorCheck 106, SeniorFlowCheck 49 et tous les autres tests OK, GoldenDump identique. Rendu des portées et des trois icônes vérifié par image (Java2D). NON testé sur téléphone : minuteur et bip, métronome (AudioTrack), import et affichage des PDF, mise en page des portées à l'écran, icônes sur le chemin.

## Version 6.1 : saxophone, corrections et plan de 24 semaines
- Plan unique de 24 semaines : les trois macro-cycles (huit semaines chacun, deux méso-cycles de quatre semaines) sont tous affichés dans l'onglet Plan, avec le titre et l'objectif de chaque macro-cycle et la durée de séance de chaque semaine. Plus d'archivage à chaque méso-cycle : « Archiver » n'apparaît qu'une fois les 24 semaines passées. Un plan de la version 6.0 (4 semaines) reste lisible : il avance d'un méso-cycle par plan archivé, et son panneau le signale.
- Interruption : pour le saxophone, seul le décalage de semaines entières est proposé.
- Liaisons : l'exercice d'articulation dessine maintenant la mesure 1 détachée (une note par coup de langue) et la mesure 2 liée par groupes de quatre notes (arcs de liaison).
- Partition rognée : les mesures de doubles croches étaient plus larges que l'écran. La portée entière se réduit désormais (jusqu'à 55 %) pour tenir dans la largeur ; l'espacement des notes courtes est resserré.
- Clé de sol redessinée en courbes de Bézier (crochet du bas, hampe, boucle du haut, grande boucle autour du sol, point central).
- Sons longs et harmoniques : le métronome est proposé (60), avec la consigne de tenir 8 temps (deux rondes).
- Fatigue : la notation de fin de séance règle directement les prochaines séances. « Fatiguées » : 5 minutes de moins sur toutes les séances suivantes (jusqu'à -10). Si la fatigue persiste malgré la réduction (deux « fatiguées » de suite, ou déjà à -10), un jour de repos est inséré le lendemain et toutes les séances suivantes sont décalées d'un jour (champ `gaps` du plan, géré par `Rules.dayDate` et `Rules.posOf`). Deux « fraîches » de suite : 5 minutes de plus (jusqu'à +10). « Correctes » : rien. Rouvrir une séance annule son ajustement et son jour de repos. Les durées minimales : 10 minutes par séance. Règles : JUGEMENT.
- Testé : MusicCheck 472, MusicFlowCheck 54 (plan de 24 semaines, ajustement, jour de repos inséré et retiré, ancien plan de 4 semaines), SeniorCheck 106 et tous les autres tests OK. GoldenDump : identique à la version précédente à la même heure (l'écart avec l'ancien fichier de référence vient de l'heure du jour). Rendu des portées (largeur de 330 px, liaisons, clé de sol) vérifié par image. NON testé sur téléphone.

## Version 6.2 : saxophone, relevé à l'oreille avec audio et doigtés
- Relevé à l'oreille : un bouton « Écouter » joue une phrase de deux mesures synthétisée par l'application (aucun fichier, aucun envoi, aucune permission). La partition est cachée ; « Voir la solution » l'affiche. Tempo réglable (−/+), choix de l'instrument (alto par défaut, ténor, soprano) : le son est transposé pour correspondre à celui de l'instrument (alto : une sixte majeure plus bas que l'écrit), ce qui permet de comparer à l'oreille avec son propre saxophone. Une phrase par semaine sur les huit semaines du macro-cycle 2 (Au clair de la lune, Ode à la joie, When the Saints Go Marching In).
- « Air simple » (macro-cycle 2) est maintenant l'air relevé de la semaine, en entier, avec le même bouton d'écoute. Au macro-cycle 1, l'air simple reste Au clair de la lune puis Ode à la joie, avec écoute.
- Morceaux choisis : When the Saints (air traditionnel, domaine public). Source : partition LilyPond de Wikibooks, recoupée avec une transcription en lettres ; la fin de la dernière phrase diffère d'une source à l'autre, j'ai gardé la version LilyPond (à comparer avec une partition officielle). The Entertainer (Joplin, domaine public) n'est PAS fournie : aucune source lisible mesure par mesure n'a pu être obtenue, et je ne la saisis pas de mémoire. St. Louis Blues (W. C. Handy, mort en 1958) n'est pas fournie : protégée jusqu'en 2029 dans les pays à 70 ans de droits d'auteur après la mort (Union européenne notamment), domaine public aux États-Unis (IMSLP, vérifié le 30 décembre 2026). Ton pays n'est pas connu de moi : NON VÉRIFIÉ pour la Suisse.
- Silences : la portée dessine maintenant pause, demi-pause, soupir, demi-soupir et quart de soupir (avec point). Dernière barre de la partition ramenée dans la largeur (elle était rognée de quelques pixels).
- Doigtés : toucher une note de n'importe quelle portée ouvre une fenêtre avec un schéma (clé d'octave, trois doigts par main) et le texte (clés d'auriculaires, bis). Table dans `Fingering.java`, hauteurs écrites si♭3 à fa6, identique pour soprano, alto, ténor et baryton. De si♭3 à do♯6 : doigtés de base (Woodwind Fingering Guide et tableau de doigtés de base consultés le 30 décembre 2026). De ré6 à fa6 (clés de palme) : marqué « à confirmer ». Aucun avis de professeur : JUGEMENT.
- Testé : Music62Check 72 (mesures de 4 temps, phrases, relevé de chaque semaine, fréquence synthétisée 440 Hz et transposition, silences, doigtés des 32 notes, détection du toucher), MusicCheck 488, MusicFlowCheck 54, tous les autres tests OK. Rendu des silences et de la barre finale vérifié par image. NON testé sur téléphone : lecture audio (AudioTrack), qualité du son, toucher sur les notes, fenêtre et schéma de doigté, tempos.
