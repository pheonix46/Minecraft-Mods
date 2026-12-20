# Raccourcis de commandes

Mod **Fabric** côté client pour **Minecraft Java 26.3** : une barre de boutons au-dessus de l'inventaire pour lancer vos commandes de serveur (ou envoyer un message dans le chat) en un clic, et un **tri prudent** de l'inventaire et des coffres.

## Fonctionnement

- Chaque bouton affiche l'icône d'un bloc ou d'un objet du jeu ; au survol, son nom et sa commande.
- Un texte qui commence par `/` est envoyé comme **commande** (`/craft`, `/hiver`…), tout autre texte comme **message de chat** (« GG! »).
- Le bouton **⚙** au bout de la barre ouvre l'écran **Commandes de l'inventaire**, en jeu :
  - ↑ ↓ pour réordonner, ✔ / ✘ pour afficher ou masquer, ✕ pour supprimer ;
  - nom, commande ou message, et icône (identifiant d'objet, par exemple `minecraft:anvil`, avec aperçu ; **Tab** complète l'identifiant) ;
  - **Ajouter** (24 commandes maximum), **Réinitialiser**, **Annuler**, **Terminé**.
- La liste est enregistrée dans `config/raccourcis.json`.
- Avec **Mod Menu**, le même écran s'ouvre depuis le bouton « Config » du mod.

Commandes de départ : Établi `/craft`, Enclume `/anvil`, Tailleur de pierre `/stonecutter`, Hiver `/hiver`, GG!, Bienvenue!.

## Tri de l'inventaire et des coffres

- **Inventaire** : bouton **⇅** dans la barre, juste avant le ⚙. Trie les 27 cases principales (la barre d'action et l'armure ne bougent pas).
- **Coffres** : bouton **⇅** à droite du coffre, pour les coffres (simples et doubles), coffres piégés, tonneaux, boîtes de Shulker et coffres de l'Ender **ouverts par clic droit sur le bloc**. Pas dans les menus de plugins ni avec `/ec`.
- Le tri regroupe les piles incomplètes d'un même objet, puis range tout dans l'ordre, cases vides à la fin.
- Pendant le tri le bouton devient **■** : cliquez pour arrêter.

### Prudence (anticheat)

- Uniquement des clics normaux, un toutes les 3 ticks par défaut (environ 7 par seconde).
- Avant chaque clic, le mod vérifie que le contenu correspond exactement à ce qui était prévu ; à la moindre différence (correction du serveur, objet ajouté, coffre fermé), il s'arrête. Rien n'est perdu.
- Refusé en mode créatif ou spectateur, avec un objet sur le curseur, si un sac (bundle) est dans la zone, ou au-delà de 400 clics.
- Réglages dans `config/raccourcis-tri.json` :

```json
{
  "active": true,
  "ticksEntreClics": 3
}
```

Augmentez `ticksEntreClics` (5 ou plus) pour aller plus lentement, ou mettez `"active": false` pour retirer les boutons de tri. Testez d'abord sur un coffre sans importance.

## Installation

1. Il faut **Fabric Loader 0.20.1+** et **Fabric API** pour 26.3.
2. Copiez [`telechargement/raccourcis-commandes-1.1.0.jar`](telechargement/raccourcis-commandes-1.1.0.jar) dans le dossier `mods` de votre profil.

Le mod ne fait rien qu'on ne puisse taper soi-même dans le chat, mais vérifiez que le serveur autorise les mods clients.

## Versions

- **1.1.0** : tri prudent de l'inventaire et des coffres.
- **1.0.0** : barre de raccourcis configurable en jeu.

## Compiler

Java 25 est nécessaire.

```
./gradlew build
```

Le fichier `.jar` est créé dans `build/libs/`. `./gradlew runClient` lance une version de test du jeu avec le mod.
