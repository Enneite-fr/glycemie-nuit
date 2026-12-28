# Glycémie Nuit

Application Android qui affiche en grand, sur fond noir, la glycémie d'une autre application (CamAPS FX, Dexcom, Juggluco, xDrip+…), pour la nuit.

[Site](https://glycemie-nuit.enneite.fr) · [Télécharger l'APK](https://github.com/Enneite-fr/glycemie-nuit/releases/latest) · [Politique de confidentialité](https://enneite-fr.github.io/glycemie-nuit/)

![Glycémie Nuit affiche 117, une flèche stable et l'heure sur fond noir](play-store/images/capture-1-nuit.png)

> Affichage de confort uniquement : pour toute décision de traitement, se fier à l'application de votre capteur et à ses alarmes.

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

## Bon à savoir

- L'application n'a pas accès à Internet et ne contient ni compte, ni publicité. La glycémie reste sur le téléphone.
- L'APK des releases GitHub est en français.
- Les nouveautés de chaque version sont dans [CHANGELOG.md](CHANGELOG.md).
