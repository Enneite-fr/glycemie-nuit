# Glycémie Nuit

Application Android qui affiche en grand, sur fond noir, la glycémie d'une autre application (CamAPS FX, Dexcom, Juggluco, xDrip+…), pour la nuit.

> Affichage de confort uniquement : pour toute décision de traitement, se fier à l'application d'origine et à ses alarmes.

## Utilisation

- **Toucher l'écran** : l'éclaire pendant 15 secondes.
- Aucune popup, sauf au premier lancement pour autoriser la lecture des notifications de la source.
- **Pignon** : réglages de l'affichage et choix de la source.

## Sources

| Source | Lecture |
|---|---|
| CamAPS FX, Dexcom, autre application | notification de l'application |
| Juggluco, GlucoDataHandler | diffusion `glucodata.Minute` |
| xDrip+ | diffusion `com.eveningoutpost.dexdrip.BgEstimate` |

L'application FreeStyle Libre d'Abbott ne partage pas sa glycémie : passer par Juggluco (lecture directe du capteur) ou GlucoDataHandler (LibreLinkUp).

## Origine du code

Le code a été reconstitué à partir de l'APK 2.0 (décompilation), les sources d'origine n'étant pas disponibles. Des noms de variables et des commentaires d'origine sont donc perdus.

## Version 2.3

- Pignon et écran de réglages : luminosité de nuit, taille, couleur, unité, heure, flèche, seuils de couleur.
- Choix de la source des données.

## Version 2.2

- La popup « Dernière notification CamAPS », qui s'ouvrait par un appui long, est supprimée. Un appui long éclaire simplement l'écran.
- La popup d'autorisation, seule restante, est sur fond noir.

## Compiler

JDK 17 ou plus et SDK Android 36 :

```
./gradlew testReleaseUnitTest assembleRelease
```

Pour signer l'APK, créer `keystore.properties` à la racine (non versionné) avec `storeFile`, `storePassword`, `keyAlias` et `keyPassword`. Les mises à jour ne s'installent par-dessus une version existante que si la clé est la même.
