# Glycémie Nuit

Application Android qui affiche en grand, sur fond noir, la glycémie lue dans la notification permanente de CamAPS FX (ou diffusée par xDrip+), pour la nuit.

> Affichage de confort uniquement : pour toute décision de traitement, se fier à CamAPS FX et aux alarmes d'origine.

## Utilisation

- **Toucher l'écran** : l'éclaire pendant 15 secondes.
- **Appui long** : ouvre la popup « Dernière notification CamAPS » (valeur, ancienneté). « Détails » affiche le contenu brut de la notification.

## Origine du code

Le code a été reconstitué à partir de l'APK 2.0 (décompilation), les sources d'origine n'étant pas disponibles. Des noms de variables et des commentaires d'origine sont donc perdus.

## Version 2.1

- Popups sur fond noir avec texte clair, au lieu du gris par défaut d'Android.
- Contenu lisible (grande valeur, ancienneté) ; les données techniques passent derrière « Détails ».
- L'écran s'éclaire à l'ouverture de la popup, puis revient à la luminosité de nuit.

## Compiler

JDK 17 ou plus et SDK Android 36 :

```
./gradlew testReleaseUnitTest assembleRelease
```

Pour signer l'APK, créer `keystore.properties` à la racine (non versionné) avec `storeFile`, `storePassword`, `keyAlias` et `keyPassword`. Les mises à jour ne s'installent par-dessus une version existante que si la clé est la même.
