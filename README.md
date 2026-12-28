# Glycémie Nuit

Application Android qui affiche en grand, sur fond noir, la glycémie d'une autre application (CamAPS FX, Dexcom, Juggluco, xDrip+…), pour la nuit.

[Site](https://glycemie-nuit.enneite.fr) · [Télécharger l'APK](https://github.com/Enneite-fr/glycemie-nuit/releases/latest) · [Politique de confidentialité](https://enneite-fr.github.io/glycemie-nuit/)

![Glycémie Nuit affiche 117, une flèche stable et l'heure sur fond noir](play-store/images/capture-1-nuit.png)

> Affichage de confort uniquement : pour toute décision de traitement, se fier à l'application d'origine et à ses alarmes.

## Utilisation

- **Toucher l'écran** : le rallume ou l'éclaire pendant 15 secondes, et montre le pignon.
- **Deux touchers rapides** : écran noir complet.
- Aucune popup, sauf au premier lancement pour autoriser la lecture des notifications de la source.
- **Pignon** : réglages de l'affichage et choix de la source.
- **Widgets** : la glycémie sans ouvrir l'application, voir ci-dessous.

## Widgets

![Exemples de widgets : fond clair, fond transparent, valeur basse en rouge, valeur ancienne barrée](images/widgets.png)

Ils affichent la dernière glycémie, la flèche de tendance et l'heure de la mesure. Une valeur barrée a plus de 10 minutes : ne pas s'y fier.

- **Écran d'accueil** : appui long, Widgets, Glycémie Nuit, ou « Ajouter à l'écran d'accueil » dans l'onglet « Widget » des paramètres. Cet onglet règle la couleur et la transparence du fond, la couleur du texte, les couleurs hypo et hyper, la flèche et l'heure.
- **Écran de verrouillage et AOD des Samsung récents** : appui long sur l'écran de verrouillage, Widgets, Glycémie Nuit, en 1x1 ou 2x1. Samsung y impose la couleur de l'horloge, sans fond, et la glycémie est visible sans déverrouiller. Samsung ne documente pas ces widgets ; ils fonctionnent sur un Galaxy S25 Ultra sous One UI 9.

## Sources

| Source | Lecture |
|---|---|
| CamAPS FX, Dexcom, autre application | notification de l'application |
| Juggluco, GlucoDataHandler | diffusion `glucodata.Minute` |
| xDrip+ | diffusion `com.eveningoutpost.dexdrip.BgEstimate` |

L'application FreeStyle Libre d'Abbott ne partage pas sa glycémie : passer par Juggluco (lecture directe du capteur) ou GlucoDataHandler (LibreLinkUp).

## Langues

Tous les textes sont en français dans `app/src/main/res/values/strings.xml`. Pour les autres langues, la Play Console de Google les traduit à chaque version envoyée : rubrique « Grow users > Translations > App strings » de la console en anglais. L'application reste ainsi sans accès à Internet.

L'APK des releases GitHub ne passe pas par Google Play : il est seulement en français. « BAS » et « HAUT » ne sont pas traduits automatiquement, pour éviter un contresens : ils deviennent « LOW » et « HIGH » hors du français.

## Origine du code

Le code a été reconstitué à partir de l'APK 2.0 (décompilation), les sources d'origine n'étant pas disponibles. Des noms de variables et des commentaires d'origine sont donc perdus.

## Compiler

JDK 17 ou plus et SDK Android 36 :

```
./gradlew testReleaseUnitTest assembleRelease
```

Pour signer l'APK, créer `keystore.properties` à la racine (non versionné) avec `storeFile`, `storePassword`, `keyAlias` et `keyPassword`. Les mises à jour ne s'installent par-dessus une version existante que si la clé est la même.

## Tests et releases

Les tests se lancent sur GitHub à chaque envoi sur `main` et à chaque pull request (onglet Actions, « Tests »).

Pour publier une version, augmenter `versionCode` et `versionName` dans `app/build.gradle`, la décrire dans `CHANGELOG.md` et envoyer sur `main` : la release est créée automatiquement, avec ces notes. Si la version a déjà une release, rien n'est publié.

L'APK est testé, signé et joint à la release. Le fichier AAB à envoyer dans la Play Console n'y est pas : il se télécharge pendant 90 jours depuis l'exécution « Release » de l'onglet Actions, partie « Artifacts », `play-store`. Il faut pour cela deux secrets dans Settings > Secrets and variables > Actions : `KEYSTORE_BASE64` (le fichier de clé en base64) et `KEYSTORE_PASSWORD`.

## Site de présentation

Le dossier `site/` contient la page de https://glycemie-nuit.enneite.fr, en HTML et CSS, sans compilation :

- `public/` : les fichiers à servir ;
- `nginx/glycemie-nuit.conf` : le bloc `server` à ajouter à un nginx partagé avec d'autres sites ;
- `compose.yaml` : un conteneur nginx prêt à l'emploi, si aucun n'est déjà en place.

La mise en place est décrite dans [site/README.md](site/README.md).

## Play Store

Les textes et les images de la fiche sont dans `play-store/`. La politique de confidentialité est dans `docs/index.html`, publiée par GitHub Pages sur https://enneite-fr.github.io/glycemie-nuit/. Les captures d'écran sont dessinées par `StoreScreenshotsTest` dans `app/build/popups/store-*.png`.
