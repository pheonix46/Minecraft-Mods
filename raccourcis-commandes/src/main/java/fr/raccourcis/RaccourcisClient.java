package fr.raccourcis;

import fr.raccourcis.navigateur.Navigateur;
import java.net.URI;
import fr.raccourcis.entites.CompteurEntites;
import fr.raccourcis.entites.EntitesConfig;
import fr.raccourcis.gui.BoutonModerne;
import fr.raccourcis.scoreboard.ScoreboardConfig;
import fr.raccourcis.scoreboard.ScoreboardModerne;
import fr.raccourcis.gui.Cadres;
import fr.raccourcis.gui.BarreConfig;
import fr.raccourcis.gui.BarreRaccourcis;
import fr.raccourcis.gui.EcranModerne;
import fr.raccourcis.mixin.AbstractContainerScreenAccessor;
import fr.raccourcis.coffre.Recherche;
import fr.raccourcis.coffre.Verrous;
import fr.raccourcis.shulker.MemoireEnder;
import fr.raccourcis.tri.Depot;
import fr.raccourcis.tri.Retrait;
import fr.raccourcis.tri.TriConfig;
import fr.raccourcis.tri.Trieur;
import fr.raccourcis.shulker.ApercuShulker;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.ClientTooltipComponentCallback;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.ShulkerBoxScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;

public class RaccourcisClient implements ClientModInitializer {
	public static final String MOD_ID = "raccourcis";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	/** Délai pendant lequel un menu qui s'ouvre est considéré comme ouvert par un raccourci. */
	private static final long DELAI_RACCOURCI_MS = 4000;

	private static long derniereCommande;
	/** Le menu ouvert par le dernier raccourci, pour garder le bouton retour s'il est réinitialisé. */
	private static Screen ecranDuRaccourci;

	@Override
	public void onInitializeClient() {
		RaccourcisConfig.charger();
		BarreConfig.charger();
		TriConfig.charger();
		Trieur.enregistrer();
		Depot.enregistrer();
		Retrait.enregistrer();
		Verrous.enregistrer();
		MemoireEnder.charger();
		Navigateur.enregistrer();
		fr.raccourcis.chat.ChatConfig.charger();
		fr.raccourcis.chat.JournalChat.purger();
		EntitesConfig.charger();
		CompteurEntites.enregistrer();
		ScoreboardConfig.charger();
		ScoreboardModerne.enregistrer();
		ClientTooltipComponentCallback.EVENT.register(donnees ->
				donnees instanceof ApercuShulker apercu ? new ApercuShulker.Grille(apercu) : null);
		ScreenEvents.AFTER_INIT.register(RaccourcisClient::apresOuverture);
	}

	private static void apresOuverture(Minecraft minecraft, Screen ecran, int largeur, int hauteur) {
		if (ecran instanceof InventoryScreen inventaire) {
			ecranDuRaccourci = null;
			ajouterBarre(minecraft, inventaire);
			Verrous.installer(inventaire);
			return;
		}
		if (!(ecran instanceof AbstractContainerScreen<?> menu) || ecran instanceof CreativeModeInventoryScreen) {
			return;
		}
		boolean outilsCoffre = TriConfig.active() && Trieur.triable(ecran);
		if (outilsCoffre) {
			ajouterTriCoffre(minecraft, menu);
		}
		if (Trieur.coffreEnder(ecran)) {
			MemoireEnder.suivre(menu);
		}
		// La recherche passe avant les verrous : quand on écrit, la touche V va dans le champ.
		if (ecran instanceof ContainerScreen || ecran instanceof ShulkerBoxScreen) {
			Recherche.ajouter(menu, () -> outilsCoffre ? 3 * (BoutonModerne.TAILLE + 2) : 0);
		}
		Verrous.installer(menu);
		boolean ouvertParRaccourci = System.currentTimeMillis() - derniereCommande <= DELAI_RACCOURCI_MS;
		if (BarreConfig.retour() && (BarreConfig.retourPartout() || ouvertParRaccourci || ecran == ecranDuRaccourci)) {
			derniereCommande = 0;
			ecranDuRaccourci = ecran;
			ajouterRetour(minecraft, menu);
		}
	}

	/** La barre de raccourcis au-dessus de l'inventaire, dans son cadre. */
	private static void ajouterBarre(Minecraft minecraft, InventoryScreen inventaire) {
		List<AbstractWidget> boutons = new ArrayList<>();
		for (Raccourci raccourci : RaccourcisConfig.liste()) {
			if (!raccourci.actif) {
				continue;
			}
			Raccourci copie = raccourci.copie();
			BoutonModerne bouton = BoutonModerne.icone(copie.pileIcone(), Component.literal(copie.nom),
					b -> executer(minecraft, copie));
			Component detail = Component.literal(copie.commande.isEmpty() ? Langue.t("(vide)", "(empty)") : copie.commande)
					.withStyle(copie.estCommande() ? ChatFormatting.GRAY : ChatFormatting.YELLOW);
			bouton.setTooltip(Tooltip.create(Component.literal(copie.nom).append("\n").append(detail)));
			boutons.add(bouton);
		}
		int premierOutil = boutons.size();
		BoutonModerne tri = TriConfig.active() ? boutonTri(minecraft, inventaire) : null;
		if (tri != null) {
			boutons.add(tri);
		}
		BoutonModerne reglages = BoutonModerne.icone(new ItemStack(Items.COMPARATOR), Component.literal(Langue.t("Réglages", "Settings")),
				b -> minecraft.gui.setScreen(EcranModerne.ouvrir(inventaire)));
		reglages.setTooltip(Tooltip.create(Component.literal(Langue.t("Réglages", "Settings"))
				.append(Component.literal(Langue.t("\nRaccourcis, barre, tri, compteur d'entités et scoreboard", "\nShortcuts, bar, sorting, entity counter and scoreboard")).withStyle(ChatFormatting.GRAY))));
		boutons.add(reglages);

		Cadres cadre = new Cadres();
		List<AbstractWidget> widgets = Screens.getWidgets(inventaire);
		// Le cadre est ajouté en premier pour être dessiné sous les boutons.
		widgets.add(cadre);
		widgets.addAll(boutons);
		placer(inventaire, cadre, boutons, premierOutil);
		// Le panneau se décale quand on ouvre le livre de recettes : on replace la barre à chaque image.
		ScreenEvents.beforeExtract(inventaire).register((s, graphics, x, y, delta) -> {
			placer(inventaire, cadre, boutons, premierOutil);
			if (tri != null) {
				majBoutonTri(tri);
			}
		});
	}

	private static BoutonModerne boutonTri(Minecraft minecraft, Screen ecran) {
		BoutonModerne bouton = BoutonModerne.texte(Component.literal("⇅"), BoutonModerne.TAILLE,
				b -> Trieur.basculer(minecraft, ecran));
		majBoutonTri(bouton);
		return bouton;
	}

	private static void majBoutonTri(BoutonModerne bouton) {
		boolean enCours = Trieur.enCours();
		int ticks = TriConfig.ticksEntreClics();
		bouton.setAlerte(enCours);
		bouton.setMessage(Component.literal(enCours ? "■" : "⇅"));
		bouton.setTooltip(Tooltip.create(enCours
				? Component.literal(Langue.t("Arrêter le tri", "Stop sorting"))
				: Component.literal(Langue.t("Trier", "Sort")).append(Component.literal(Langue.t("\nVitesse : ", "\nSpeed: ") + TriConfig.nomVitesse(ticks)
						+ " (" + TriConfig.clicsParSeconde(ticks) + Langue.t(" clics/s)", " clicks/s)")).withStyle(ChatFormatting.GRAY))));
	}

	/** Boutons de tri et de dépôt à droite d'un vrai coffre. */
	private static void ajouterTriCoffre(Minecraft minecraft, AbstractContainerScreen<?> coffre) {
		BoutonModerne tri = boutonTri(minecraft, coffre);
		BoutonModerne depot = BoutonModerne.icone(new ItemStack(Items.HOPPER), Langue.c("Déposer", "Deposit"),
				b -> Depot.lancer(minecraft));
		depot.setTooltip(Tooltip.create(Langue.c("Déposer", "Deposit").copy().append(Langue.c(
				"\nEnvoie dans le coffre les objets de l'inventaire qu'il contient déjà (sauf barre d'action et cases verrouillées).",
				"\nMoves into the chest the items it already contains (except hotbar and locked slots).").copy()
				.withStyle(ChatFormatting.GRAY))));
		BoutonModerne retrait = BoutonModerne.icone(new ItemStack(Items.DROPPER), Langue.c("Retirer", "Withdraw"),
				b -> Retrait.lancer(minecraft));
		retrait.setTooltip(Tooltip.create(Langue.c("Retirer", "Withdraw").copy().append(Langue.c(
				"\nPrend dans le coffre les objets que vous avez déjà dans l'inventaire (cases principales et barre d'action). S'arrête si l'inventaire est plein.",
				"\nTakes from the chest the items you already have in your inventory (main slots and hotbar). Stops when your inventory is full.").copy()
				.withStyle(ChatFormatting.GRAY))));
		Screens.getWidgets(coffre).add(tri);
		Screens.getWidgets(coffre).add(depot);
		Screens.getWidgets(coffre).add(retrait);
		Runnable placer = () -> {
			AbstractContainerScreenAccessor acces = (AbstractContainerScreenAccessor) coffre;
			tri.setX(acces.raccourcis$getLeftPos() + acces.raccourcis$getImageWidth() + 2);
			tri.setY(acces.raccourcis$getTopPos());
			depot.setX(tri.getX());
			depot.setY(tri.getY() + BoutonModerne.TAILLE + 2);
			retrait.setX(tri.getX());
			retrait.setY(depot.getY() + BoutonModerne.TAILLE + 2);
		};
		placer.run();
		ScreenEvents.beforeExtract(coffre).register((s, graphics, x, y, delta) -> {
			placer.run();
			majBoutonTri(tri);
		});
	}

	/** « ← Inventaire » au-dessus d'un menu ouvert par un raccourci (/craft, /anvil…). */
	private static void ajouterRetour(Minecraft minecraft, AbstractContainerScreen<?> menu) {
		BoutonModerne retour = BoutonModerne.texte(Component.literal(Langue.t("← Inventaire", "← Inventory")), 0, b -> retourInventaire(minecraft));
		retour.setTooltip(Tooltip.create(Component.literal(Langue.t("Fermer ce menu et revenir à l'inventaire", "Close this menu and go back to the inventory"))));
		Screens.getWidgets(menu).add(retour);
		Runnable placer = () -> {
			AbstractContainerScreenAccessor acces = (AbstractContainerScreenAccessor) menu;
			retour.setX(acces.raccourcis$getLeftPos());
			retour.setY(acces.raccourcis$getTopPos() - BoutonModerne.TAILLE - 3);
		};
		placer.run();
		ScreenEvents.beforeExtract(menu).register((s, graphics, x, y, delta) -> placer.run());
	}

	private static void retourInventaire(Minecraft minecraft) {
		LocalPlayer joueur = minecraft.player;
		if (joueur == null) {
			return;
		}
		ecranDuRaccourci = null;
		// Fermeture normale (comme Échap) : le serveur rend les objets posés dans le menu.
		joueur.closeContainer();
		minecraft.gui.setScreen(new InventoryScreen(joueur));
	}

	/** Centre la barre au-dessus du panneau d'inventaire. */
	private static void placer(InventoryScreen inventaire, Cadres cadre, List<AbstractWidget> boutons, int premierOutil) {
		AbstractContainerScreenAccessor acces = (AbstractContainerScreenAccessor) inventaire;
		int centre = acces.raccourcis$getLeftPos() + acces.raccourcis$getImageWidth() / 2;
		BarreRaccourcis.placer(centre, acces.raccourcis$getTopPos(), cadre, boutons, premierOutil);
	}

	/**
	 * « /commande » est envoyée comme une commande, une adresse web (https://…) s'ouvre dans le navigateur,
	 * tout le reste part comme un message dans le chat.
	 */
	public static void executer(Minecraft minecraft, Raccourci raccourci) {
		if (minecraft.player == null) {
			return;
		}
		ClientPacketListener connexion = minecraft.player.connection;
		String texte = raccourci.commande.trim();
		if (texte.isEmpty()) {
			return;
		}
		if (Navigateur.estAdresseWeb(texte)) {
			// Une adresse web : le navigateur du jeu s'il est là, sinon la fenêtre habituelle du jeu
			// (ouvrir dans le navigateur de l'ordinateur, copier ou annuler).
			if (!Navigateur.ouvrir(texte)) {
				try {
					ConfirmLinkScreen.confirmLinkNow(minecraft.gui.screen(), URI.create(texte));
				} catch (IllegalArgumentException ignored) {
				}
			}
			return;
		}
		if (texte.startsWith("/")) {
			String commande = texte.substring(1).trim();
			if (!commande.isEmpty()) {
				derniereCommande = System.currentTimeMillis();
				connexion.sendCommand(commande);
			}
		} else {
			connexion.sendChat(texte);
		}
	}
}
