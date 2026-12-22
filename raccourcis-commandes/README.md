# Raccourcis de commandes

Mod **Fabric** côté client pour **Minecraft Java 26.3** : une barre de boutons au-dessus de l'inventaire pour lancer vos commandes de serveur (ou envoyer un message dans le chat) en un clic, un **tri prudent** de l'inventaire et des coffres, un **compteur d'entités** à l'écran, et un **scoreboard** restylé à placer librement.

## Fonctionnement

- La barre est présentée dans un cadre sombre aux coins arrondis (opacité réglable) ; chaque bouton affiche l'icône d'un bloc ou d'un objet du jeu et, au survol, son nom et sa commande. Sur plusieurs lignes, les lignes sont équilibrées.
- Un texte qui commence par `/` est envoyé comme **commande** (`/craft`, `/hiver`…), tout autre texte comme **message de chat** (« GG! »).
- Quand un raccourci de commande ouvre un menu (`/craft`, `/anvil`…), un bouton **← Inventaire** apparaît au-dessus : un clic ferme le menu et rouvre directement l'inventaire, sans passer par Échap puis la touche d'inventaire. Réglage « Jamais / Après un raccourci / Partout » : avec **Partout**, le bouton est dans tous les menus de conteneur (coffres, four, villageois, enclume, menus de plugins…), pas dans le chat, les pancartes ni les livres.
- Le bouton **réglages** (un comparateur) au bout de la barre ouvre un seul écran pour tout le mod, avec des onglets :
  - **Raccourcis** : ↑ ↓ pour réordonner, ✔ / ✘ pour afficher ou masquer, ✕ pour supprimer ; nom, commande ou message, et icône (identifiant d'objet, par exemple `minecraft:anvil`, avec aperçu ; **Tab** complète l'identifiant) ; **+ Ajouter** (24 commandes maximum), **Réinitialiser**, **Annuler**, **Terminé**. Enregistré en quittant l'onglet ; « Annuler » oublie les changements.
  - **Barre et tri** : opacité du fond de la barre (invisible à opaque), boutons par ligne (Auto, 6, 8, 10, 12, 16), bouton « ← Inventaire » (jamais, après un raccourci, partout), tri activé ou non et sa vitesse. Un aperçu de la barre montre l'effet tout de suite.
  - **Entités** et **Scoreboard** : voir plus bas.
- L'écran rouvre le dernier onglet utilisé.
- Avec **Mod Menu**, le même écran s'ouvre depuis le bouton « Config » du mod.
- Réglages enregistrés dans `config/raccourcis-commandes/raccourcis.json` (la liste) et `config/raccourcis-commandes/barre.json` (la barre).

Commandes de départ : Établi `/craft`, Enclume `/anvil`, Tailleur de pierre `/stonecutter`, Hiver `/hiver`, GG!, Bienvenue!.

## Tri de l'inventaire et des coffres

- **Inventaire** : bouton **⇅** dans la barre, juste avant le bouton réglages. Trie les 27 cases principales (la barre d'action et l'armure ne bougent pas).
- **Coffres** : bouton **⇅** à droite du coffre, pour les coffres (simples et doubles), coffres piégés, tonneaux, boîtes de Shulker et coffres de l'Ender **ouverts par clic droit sur le bloc**. Pas dans les menus de plugins ni avec `/ec`.
- Le tri regroupe les piles incomplètes d'un même objet, puis range tout dans l'ordre, cases vides à la fin.
- **Boîtes de Shulker** : rangées ensemble. Les boîtes renommées passent devant, par ordre alphabétique. Les autres suivent le réglage « Ordre » :
  - **par contenu** (par défaut) : une seule sorte d'objet avant les mélanges, objets dans l'ordre de l'inventaire créatif, les plus pleines d'abord ;
  - **par couleur** : la couleur, puis le contenu ;
  - **par nom** : ordre alphabétique du nom affiché.

  Les boîtes vides vont à la fin ou au début (réglage « Boîtes vides »). Avec « Déplacer les Shulker : Non », le tri range tout le reste autour des boîtes, qui restent à leur place.

  Le contenu d'une Shulker rangée dans un coffre ne peut pas être trié (le jeu ne permet pas de l'ouvrir là) ; posée et ouverte, elle a son bouton ⇅.
- Pendant le tri le bouton devient **■** : cliquez pour arrêter.

### Prudence (anticheat)

- Uniquement des clics normaux, à la vitesse choisie dans les réglages (onglet « Barre et tri ») :

| Vitesse | Clics par seconde |
|---|---|
| Très lente | 2,5 |
| Lente | 4 |
| Normale (par défaut) | 6,7 |
| Rapide | 10 |
| Très rapide | 20 (risqué face à un anticheat) |

- Avant chaque clic, le mod vérifie que le contenu correspond exactement à ce qui était prévu ; à la moindre différence (correction du serveur, objet ajouté, coffre fermé), il s'arrête. Rien n'est perdu.
- Refusé en mode créatif ou spectateur, avec un objet sur le curseur, si un sac (bundle) est dans la zone, ou au-delà de 400 clics.
- Réglages dans `config/raccourcis-commandes/tri.json` :

```json
{
  "active": true,
  "ticksEntreClics": 3
}
```

`ticksEntreClics` est le nombre de ticks entre deux clics (le bouton de vitesse le modifie) ; vous pouvez aussi l'éditer à la main, ou mettez `"active": false` pour retirer les boutons de tri. Testez d'abord sur un coffre sans importance.

## Outils des coffres

- **Déposer dans le coffre** : le bouton entonnoir, sous ⇅ à côté d'un coffre, range dans le coffre les objets de votre inventaire **qu'il contient déjà** (barre d'action et cases verrouillées exclues). Les clics suivent la vitesse du tri.
- **Retirer** (bouton dropper, sous l'entonnoir) : prend dans le coffre les piles dont l'objet est déjà dans votre inventaire (cases principales et barre d'action). C'est l'inverse du dépôt rapide ; il s'arrête proprement quand l'inventaire est plein.
- **Recherche** : un champ « Rechercher… » à droite du coffre. Les objets qui correspondent sont encadrés, les autres grisés ; les boîtes de Shulker qui contiennent l'objet cherché sont encadrées aussi. Les accents sont ignorés. Échap ou Entrée pour quitter le champ. Réglage « Recherche » (onglet Barre et tri) : **Discret** (cadre bleu fin), **Marqué** (par défaut : cadre jaune épais, voile coloré, autres cases assombries) ou **Très visible** (le cadre pulse).
- **Cases verrouillées** : survolez une case de votre inventaire et appuyez sur **V** (modifiable dans Options → Contrôles). Un petit cadenas en haut à gauche de la case l'indique ; le tri et le dépôt n'y touchent plus. Encore V pour la déverrouiller.
- **Anti-perte** : l'objet d'une case verrouillée ne peut pas être jeté (touche Q, Ctrl + Q, ou lâché hors de l'inventaire) ; il reste en main et un message le dit. Option (désactivée par défaut) : bloquer aussi le shift-clic et les touches 1-9 vers un coffre ou un menu du serveur. Le verrou protège la case, pas l'objet : rien ne le protège à la mort.

## Chat amélioré

Onglet **Chat** des réglages, chaque fonction s'active séparément ; tout se passe dans votre jeu, le serveur ne voit rien de différent.

- **Heure** `[14:32]` devant chaque nouveau message.
- **Messages répétés** regroupés en une ligne : « (x2) », « (x3) »…
- **Historique** de 100, 300, 500 (par défaut) ou 1000 lignes, au lieu de 100.
- **Ctrl + clic** sur une ligne du chat : elle est copiée dans le presse-papier, sans l'heure.
- **Enregistrement** (désactivé par défaut) : les messages reçus sont écrits en texte brut, un fichier par jour, dans `config/raccourcis-commandes/logs/<serveur>/aaaa-mm-jj.txt` (dossier `solo` hors serveur), une ligne `[14:32:05] <Pseudo> message` par message. Les messages privés (`/msg`) sont exclus, sauf si l'option est activée ; les messages privés d'un serveur qui utilise un autre format que celui du jeu peuvent être enregistrés. Réglages : conservation de 7, 30, 90 jours ou toujours, taille maximale de 10, 50 ou 200 Mo, boutons « Ouvrir le dossier » et « Vider les logs » (avec confirmation). La purge se fait au lancement et ne touche que les fichiers dont le nom est une date. Les fichiers sont en clair sur votre disque et rien n'est envoyé : vérifiez la règle du serveur avant de l'activer.
- Réglages dans `config/raccourcis-commandes/chat.json`.
- **Mémoire du coffre de l'Ender** : à chaque fermeture d'un coffre de l'Ender, son contenu est noté (pour chaque serveur et chaque monde). Au survol d'un coffre de l'Ender dans l'inventaire, une grille montre ce dernier contenu connu, avec depuis quand (« Vu il y a 5 min »). Enregistré dans `config/raccourcis-commandes/ender.json`.

## Navigateur dans le jeu

Un navigateur web dans Minecraft, pour consulter un wiki ou la page de vote sans quitter le jeu. Il demande le mod **[MCEF Modern](https://modrinth.com/mod/mcef-modern)** (Chromium), qui reste **facultatif** : sans lui, le reste du mod fonctionne normalement, simplement sans navigateur.

- **Touche N** (modifiable dans Options → Contrôles) : ouvre le navigateur sur la dernière page consultée. Boutons précédent / suivant / recharger, barre d'adresse (une adresse, ou des mots pour une recherche), zoom − / +, favoris ☆ et leurs raccourcis sous la barre. Échap ferme le navigateur.
- **Liens du chat** : la fenêtre « Voulez-vous ouvrir ce lien ? » gagne un bouton **« Ouvrir dans le jeu »**.
- **Raccourcis web** : un raccourci de la barre dont la commande est une adresse (`https://…`) ouvre cette page dans le navigateur du jeu (sans MCEF Modern ou navigateur désactivé : la fenêtre habituelle du jeu, pour l'ouvrir dans votre navigateur ou la copier). L'adresse n'est jamais envoyée dans le chat.
- **Onglet « Navigateur »** des réglages : activer / désactiver le navigateur, le bouton des liens du chat, le zoom (automatique ou fixe), ouvrir le navigateur et gérer les favoris.
- **Premier lancement** : Chromium (environ 360 Mo) est téléchargé une seule fois dans `config/mcef-modern`. Réglages et favoris dans `config/raccourcis-commandes/navigateur.json`.
- Le navigateur ne remplit rien à votre place (ni captcha ni mot de passe) : c'est une simple fenêtre web.

## Langues

Le mod suit la langue du jeu : **français**, ou **anglais** pour toutes les autres langues.

## Aperçu des boîtes de Shulker

- Au survol d'une boîte de Shulker, une **grille** montre son contenu (icônes et quantités, à leur place), à la place de la liste de texte du jeu.
- La grille et le cadre de l'infobulle prennent la **couleur de la boîte**.
- Sous la grille, un **résumé** : cases occupées et quantité (« 2/27 cases · 128 Pierre »), ou nombre de sortes d'objets pour une boîte mélangée.
- Une **jauge de remplissage** sous l'icône de chaque boîte, comme celle du sac : bleue, rouge quand la boîte est pleine.
- Réglages « Aperçu au survol » et « Jauge de remplissage » dans la section Boîtes de Shulker de l'onglet Barre et tri.

## Compteur d'entités

Un petit panneau, du même style que la barre, affiche les entités autour de vous : l'œuf d'apparition, le nom et le nombre de chaque entité, les plus nombreuses en premier, avec le total en haut. La couleur du nombre indique la famille (rouge : hostile, vert : animal, bleu : aquatique, violet : chauve-souris, doré : joueur).

- **Touche J** : afficher ou masquer (modifiable dans Options → Contrôles).
- Onglet **Entités** des réglages, sans aucun nombre à taper :
  - **Affichage** (Oui / Non), **Position** (placement libre, voir ci-dessous), **Portée** (16, 32, 64, 128 blocs ou tout le chargé) ;
  - **Compter** (créatures seulement, ou tout : objets au sol, chariots, flèches…), **Lignes** (5, 8, 12, 20 ou toutes), **Taille** (petite, normale, grande).
- **Placement libre** : le bouton **Position** ouvre un écran sans flou où l'on **fait glisser** le compteur à la souris (il s'aimante aux bords et au centre) ; la **molette** sur le compteur change sa taille (50 % à 200 %) ; **Position d'origine** le remet en haut à gauche. La position est enregistrée en proportion de l'écran.
- À la place des listes blanche et noire : une seule liste de toutes les entités, avec recherche. Pour chacune, un clic choisit :
  - **Auto** : affichée si présente ;
  - **Toujours** : épinglée en haut, même à 0 ;
  - **Jamais** : masquée.
- Réglages enregistrés dans `config/raccourcis-commandes/entites.json`.

Le mod ne compte que les entités que le serveur envoie à votre jeu : la portée réelle dépend donc du serveur.

## Scoreboard

Le tableau de droite (scoreboard) garde son contenu (lignes, couleurs et ordre envoyés par le serveur), mais prend le style de la barre et se place où vous voulez.

- Onglet **Scoreboard** des réglages : l'écran de placement, sans flou, avec le tableau à sa vraie place.
  - **Glissez** le tableau à la souris : il s'aimante aux bords et au centre de l'écran.
  - **Molette** sur le tableau : taille de 50 % à 200 %.
  - **Style** : Moderne, D'origine (le tableau du jeu) ou Masqué ; **Fond** : léger, moyen ou fort ; **Nombres** : afficher ou masquer les nombres rouges ; **Position d'origine**.
- La position est enregistrée en proportion de l'écran : le tableau reste au même endroit si la fenêtre change de taille.
- Réglages dans `config/raccourcis-commandes/scoreboard.json`.

## Installation

1. Il faut **Fabric Loader 0.20.1+** et **Fabric API** pour 26.3.
2. Copiez [`telechargement/raccourcis-1.13.0-fabric-26.3.jar`](telechargement/raccourcis-1.13.0-fabric-26.3.jar) dans le dossier `mods` de votre profil (retirez l'ancienne version du mod s'il y en a une).
3. Facultatif, pour le navigateur : ajoutez aussi [MCEF Modern](https://modrinth.com/mod/mcef-modern) 0.3.4+ pour 26.3 au dossier `mods`.

Le mod ne fait rien qu'on ne puisse taper soi-même dans le chat, mais vérifiez que le serveur autorise les mods clients.

## Versions

- **1.13.0** : nouveau bouton « Retirer » à droite des coffres : prend dans le coffre les objets que vous avez déjà dans l'inventaire (inverse du dépôt rapide), s'arrête si l'inventaire est plein.
- **1.12.0** : le clavier fonctionne enfin dans les pages web du navigateur (Minecraft 26.3 n'envoie plus les caractères tapés sans demande du champ), recherche des coffres plus visible (réglage Discret / Marqué / Très visible) et bouton « ← Inventaire » réglable, avec un mode « Partout » pour tous les menus de conteneur.
- **1.11.0** : enregistrement du chat dans des fichiers texte par jour (désactivé par défaut), avec conservation et taille maximale réglables, messages privés exclus par défaut.
- **1.10.1** : toute la configuration est rangée dans un seul dossier, `config/raccourcis-commandes/` (un fichier par fonction). Les anciens fichiers `config/raccourcis-*.json` sont déplacés automatiquement au premier lancement : copie, vérification, puis suppression de l'ancien seulement si la copie est identique.
- **1.10.0** : chat amélioré (heure, messages répétés regroupés, historique plus long, Ctrl + clic pour copier) et anti-perte des objets verrouillés (Q, lâcher hors de l'inventaire, shift-clic en option).
- **1.9.1** : le cadenas des cases verrouillées passe en haut à gauche, à cheval sur le bord de la case, pour ne plus cacher la barre d'usure des outils ; le fichier s'appelle désormais `raccourcis-<version>-fabric-<version de Minecraft>.jar`.
- **1.9.0** : navigateur web dans le jeu (touche N, avec MCEF Modern, facultatif), bouton « Ouvrir dans le jeu » pour les liens du chat, raccourcis vers une adresse web, onglet « Navigateur » dans les réglages.
- **1.8.1** : l'infobulle d'un objet passe de nouveau devant les cadenas et le surlignage de la recherche ; cadenas plus petit, en bas à gauche de la case, pour ne cacher ni l'objet ni la quantité.
- **1.8.0** : dépôt rapide dans le coffre, recherche dans les coffres (aussi dans les Shulker), cases verrouillées (touche V), mémoire du coffre de l'Ender, traduction anglaise, licence CC0 dans la fiche du mod (elle indiquait MIT par erreur).
- **1.7.0** : tri des Shulker affiné (boîtes renommées devant, ordre de l'inventaire créatif, les plus pleines d'abord, ordre par contenu / couleur / nom, vides au début ou à la fin, Shulker laissées en place au choix), jauge de remplissage et résumé du contenu.
- **1.6.0** : boîtes de Shulker triées par contenu, aperçu du contenu en grille aux couleurs de la boîte.
- **1.5.5** : compteur d'entités déplaçable à la souris, taille à la molette.
- **1.5.0** : un seul bouton réglages et un écran à onglets (aussi dans Mod Menu), opacité et lignes de la barre réglables, tous les écrans modernisés.
- **1.4.0** : scoreboard restylé, placement libre à la souris, taille à la molette.
- **1.3.0** : compteur d'entités à l'écran, avec réglages simplifiés et règles Auto / Toujours / Jamais.
- **1.2.0** : nouveau style (cadre et boutons modernes), bouton « ← Inventaire » après un raccourci, réglage de la vitesse du tri en jeu.
- **1.1.0** : tri prudent de l'inventaire et des coffres.
- **1.0.0** : barre de raccourcis configurable en jeu.

## Compiler

Java 25 est nécessaire.

```
./gradlew build
```

Le fichier `.jar` (`raccourcis-<version>-fabric-26.3.jar`) est créé dans `build/libs/`. `./gradlew runClient` lance une version de test du jeu avec le mod (et MCEF Modern ; `-PsansMcef` pour la lancer sans).

## Licence

CC0 1.0 (domaine public), voir [LICENSE](LICENSE).
