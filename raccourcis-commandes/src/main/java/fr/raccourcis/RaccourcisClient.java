package fr.raccourcis;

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
import fr.raccourcis.tri.TriConfig;
import fr.raccourcis.tri.Trieur;
import fr.raccourcis.shulker.ApercuShulker;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.ClientTooltipComponentCallback;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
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
			return;
		}
		if (!(ecran instanceof AbstractContainerScreen<?> menu) || ecran instanceof CreativeModeInventoryScreen) {
			return;
		}
		if (TriConfig.active() && Trieur.triable(ecran)) {
			ajouterTriCoffre(minecraft, menu);
		}
		boolean ouvertParRaccourci = System.currentTimeMillis() - derniereCommande <= DELAI_RACCOURCI_MS;
		if (BarreConfig.retour() && (ouvertParRaccourci || ecran == ecranDuRaccourci)) {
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
			Component detail = Component.literal(copie.commande.isEmpty() ? "(vide)" : copie.commande)
					.withStyle(copie.estCommande() ? ChatFormatting.GRAY : ChatFormatting.YELLOW);
			bouton.setTooltip(Tooltip.create(Component.literal(copie.nom).append("\n").append(detail)));
			boutons.add(bouton);
		}
		int premierOutil = boutons.size();
		BoutonModerne tri = TriConfig.active() ? boutonTri(minecraft, inventaire) : null;
		if (tri != null) {
			boutons.add(tri);
		}
		BoutonModerne reglages = BoutonModerne.icone(new ItemStack(Items.COMPARATOR), Component.literal("Réglages"),
				b -> minecraft.gui.setScreen(EcranModerne.ouvrir(inventaire)));
		reglages.setTooltip(Tooltip.create(Component.literal("Réglages")
				.append(Component.literal("\nRaccourcis, barre, tri, compteur d'entités et scoreboard").withStyle(ChatFormatting.GRAY))));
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
				? Component.literal("Arrêter le tri")
				: Component.literal("Trier").append(Component.literal("\nVitesse : " + TriConfig.nomVitesse(ticks)
						+ " (" + TriConfig.clicsParSeconde(ticks) + " clics/s)").withStyle(ChatFormatting.GRAY))));
	}

	/** Bouton de tri à droite d'un vrai coffre. */
	private static void ajouterTriCoffre(Minecraft minecraft, AbstractContainerScreen<?> coffre) {
		BoutonModerne tri = boutonTri(minecraft, coffre);
		Screens.getWidgets(coffre).add(tri);
		Runnable placer = () -> {
			AbstractContainerScreenAccessor acces = (AbstractContainerScreenAccessor) coffre;
			tri.setX(acces.raccourcis$getLeftPos() + acces.raccourcis$getImageWidth() + 2);
			tri.setY(acces.raccourcis$getTopPos());
		};
		placer.run();
		ScreenEvents.beforeExtract(coffre).register((s, graphics, x, y, delta) -> {
			placer.run();
			majBoutonTri(tri);
		});
	}

	/** « ← Inventaire » au-dessus d'un menu ouvert par un raccourci (/craft, /anvil…). */
	private static void ajouterRetour(Minecraft minecraft, AbstractContainerScreen<?> menu) {
		BoutonModerne retour = BoutonModerne.texte(Component.literal("← Inventaire"), 0, b -> retourInventaire(minecraft));
		retour.setTooltip(Tooltip.create(Component.literal("Fermer ce menu et revenir à l'inventaire")));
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

	/** « /commande » est envoyée comme une commande, tout le reste comme un message dans le chat. */
	public static void executer(Minecraft minecraft, Raccourci raccourci) {
		if (minecraft.player == null) {
			return;
		}
		ClientPacketListener connexion = minecraft.player.connection;
		String texte = raccourci.commande.trim();
		if (texte.isEmpty()) {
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
