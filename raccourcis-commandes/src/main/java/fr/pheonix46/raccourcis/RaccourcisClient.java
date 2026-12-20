package fr.pheonix46.raccourcis;

import fr.pheonix46.raccourcis.entites.CompteurEntites;
import fr.pheonix46.raccourcis.entites.EcranEntites;
import fr.pheonix46.raccourcis.entites.EntitesConfig;
import fr.pheonix46.raccourcis.gui.BoutonModerne;
import fr.pheonix46.raccourcis.scoreboard.EcranScoreboard;
import fr.pheonix46.raccourcis.scoreboard.ScoreboardConfig;
import fr.pheonix46.raccourcis.scoreboard.ScoreboardModerne;
import fr.pheonix46.raccourcis.gui.Cadres;
import fr.pheonix46.raccourcis.gui.EcranConfiguration;
import fr.pheonix46.raccourcis.mixin.AbstractContainerScreenAccessor;
import fr.pheonix46.raccourcis.tri.TriConfig;
import fr.pheonix46.raccourcis.tri.Trieur;
import net.fabricmc.api.ClientModInitializer;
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

	private static final int ESPACE = 3;
	private static final int ECART_OUTILS = 7;
	private static final int MARGE_CADRE = 4;
	private static final int PAR_LIGNE = 12;
	/** Délai pendant lequel un menu qui s'ouvre est considéré comme ouvert par un raccourci. */
	private static final long DELAI_RACCOURCI_MS = 4000;

	private static long derniereCommande;
	/** Le menu ouvert par le dernier raccourci, pour garder le bouton retour s'il est réinitialisé. */
	private static Screen ecranDuRaccourci;

	@Override
	public void onInitializeClient() {
		RaccourcisConfig.charger();
		TriConfig.charger();
		Trieur.enregistrer();
		EntitesConfig.charger();
		CompteurEntites.enregistrer();
		ScoreboardConfig.charger();
		ScoreboardModerne.enregistrer();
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
		if (ouvertParRaccourci || ecran == ecranDuRaccourci) {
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
		BoutonModerne entites = BoutonModerne.icone(new ItemStack(Items.SPYGLASS), Component.literal("Compteur d'entités"),
				b -> minecraft.gui.setScreen(new EcranEntites(inventaire)));
		entites.setTooltip(Tooltip.create(Component.literal("Compteur d'entités")
				.append(Component.literal("\nRéglages et entités à afficher ou masquer (touche J : afficher/masquer)")
						.withStyle(ChatFormatting.GRAY))));
		boutons.add(entites);
		BoutonModerne scoreboard = BoutonModerne.icone(new ItemStack(Items.MAP), Component.literal("Scoreboard"),
				b -> minecraft.gui.setScreen(new EcranScoreboard(inventaire)));
		scoreboard.setTooltip(Tooltip.create(Component.literal("Scoreboard")
				.append(Component.literal("\nStyle et placement libre du tableau de droite").withStyle(ChatFormatting.GRAY))));
		boutons.add(scoreboard);
		BoutonModerne reglages = BoutonModerne.texte(Component.literal("✎"), BoutonModerne.TAILLE,
				b -> minecraft.gui.setScreen(new EcranConfiguration(inventaire)));
		reglages.setTooltip(Tooltip.create(Component.literal("Modifier les raccourcis et la vitesse du tri")));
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

	/**
	 * Centre la barre au-dessus du panneau d'inventaire, sur plusieurs lignes s'il y a beaucoup
	 * de boutons ; un petit séparateur isole les outils (tri, réglages) des raccourcis.
	 */
	private static void placer(InventoryScreen inventaire, Cadres cadre, List<AbstractWidget> boutons, int premierOutil) {
		AbstractContainerScreenAccessor acces = (AbstractContainerScreenAccessor) inventaire;
		int centre = acces.raccourcis$getLeftPos() + acces.raccourcis$getImageWidth() / 2;
		int haut = acces.raccourcis$getTopPos();
		int pas = BoutonModerne.TAILLE + ESPACE;
		int total = boutons.size();
		int lignes = (total + PAR_LIGNE - 1) / PAR_LIGNE;
		int gauche = Integer.MAX_VALUE;
		int droite = Integer.MIN_VALUE;
		int sommet = Integer.MAX_VALUE;
		int fond = Integer.MIN_VALUE;
		cadre.separateur(-1, 0);
		for (int ligne = 0; ligne < lignes; ligne++) {
			int debutLigne = ligne * PAR_LIGNE;
			int finLigne = Math.min(total, debutLigne + PAR_LIGNE);
			boolean ecart = premierOutil > debutLigne && premierOutil < finLigne;
			int largeurLigne = (finLigne - debutLigne) * pas - ESPACE + (ecart ? ECART_OUTILS : 0);
			int x = centre - largeurLigne / 2;
			int y = haut - MARGE_CADRE - 3 - (lignes - ligne) * pas + ESPACE;
			for (int i = debutLigne; i < finLigne; i++) {
				if (ecart && i == premierOutil) {
					cadre.separateur(x - ESPACE + (ECART_OUTILS + ESPACE) / 2, y);
					x += ECART_OUTILS;
				}
				AbstractWidget bouton = boutons.get(i);
				bouton.setX(x);
				bouton.setY(y);
				x += pas;
				gauche = Math.min(gauche, bouton.getX());
				droite = Math.max(droite, bouton.getRight());
				sommet = Math.min(sommet, bouton.getY());
				fond = Math.max(fond, bouton.getBottom());
			}
		}
		if (total > 0) {
			cadre.entourer(gauche, sommet, droite, fond, MARGE_CADRE);
		}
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
