package fr.pheonix46.raccourcis;

import fr.pheonix46.raccourcis.gui.BoutonIcone;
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
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.chat.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;

public class RaccourcisClient implements ClientModInitializer {
	public static final String MOD_ID = "raccourcis";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	private static final int ESPACE = 2;
	private static final int PAR_LIGNE = 12;

	@Override
	public void onInitializeClient() {
		RaccourcisConfig.charger();
		TriConfig.charger();
		Trieur.enregistrer();
		ScreenEvents.AFTER_INIT.register(RaccourcisClient::apresOuverture);
	}

	private static void apresOuverture(Minecraft minecraft, Screen ecran, int largeur, int hauteur) {
		if (!(ecran instanceof InventoryScreen inventaire)) {
			if (TriConfig.active() && ecran instanceof AbstractContainerScreen<?> coffre && Trieur.triable(ecran)) {
				ajouterTriCoffre(minecraft, coffre);
			}
			return;
		}
		List<AbstractWidget> boutons = new ArrayList<>();
		for (Raccourci raccourci : RaccourcisConfig.liste()) {
			if (!raccourci.actif) {
				continue;
			}
			Raccourci copie = raccourci.copie();
			BoutonIcone bouton = new BoutonIcone(0, 0, copie.pileIcone(), Component.literal(copie.nom),
					b -> executer(minecraft, copie));
			Component detail = Component.literal(copie.commande.isEmpty() ? "(vide)" : copie.commande)
					.withStyle(copie.estCommande() ? ChatFormatting.GRAY : ChatFormatting.YELLOW);
			bouton.setTooltip(Tooltip.create(Component.literal(copie.nom).append("\n").append(detail)));
			boutons.add(bouton);
		}
		Button reglages = Button.builder(Component.literal("⚙"),
						b -> minecraft.gui.setScreen(new EcranConfiguration(inventaire)))
				.size(BoutonIcone.TAILLE, BoutonIcone.TAILLE)
				.tooltip(Tooltip.create(Component.literal("Modifier les raccourcis")))
				.build();
		Button tri = TriConfig.active() ? boutonTri(minecraft, ecran) : null;
		if (tri != null) {
			boutons.add(tri);
		}
		boutons.add(reglages);

		List<AbstractWidget> widgets = Screens.getWidgets(ecran);
		widgets.addAll(boutons);
		placer(inventaire, boutons);
		// Le panneau se décale quand on ouvre le livre de recettes : on replace la barre à chaque image.
		ScreenEvents.beforeExtract(ecran).register((s, graphics, x, y, delta) -> {
			placer(inventaire, boutons);
			if (tri != null) {
				majBoutonTri(tri);
			}
		});
	}

	private static Button boutonTri(Minecraft minecraft, Screen ecran) {
		Button bouton = Button.builder(Component.literal("⇅"), b -> Trieur.basculer(minecraft, ecran))
				.size(BoutonIcone.TAILLE, BoutonIcone.TAILLE)
				.build();
		majBoutonTri(bouton);
		return bouton;
	}

	private static void majBoutonTri(Button bouton) {
		boolean enCours = Trieur.enCours();
		bouton.setMessage(Component.literal(enCours ? "■" : "⇅"));
		bouton.setTooltip(Tooltip.create(Component.literal(enCours
				? "Arrêter le tri"
				: "Trier (lentement, " + TriConfig.ticksEntreClics() + " ticks entre chaque clic)")));
	}

	/** Bouton de tri à droite du titre d'un vrai coffre. */
	private static void ajouterTriCoffre(Minecraft minecraft, AbstractContainerScreen<?> coffre) {
		Button tri = boutonTri(minecraft, coffre);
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

	/** Centre la barre au-dessus du panneau d'inventaire, sur plusieurs lignes s'il y a beaucoup de boutons. */
	private static void placer(InventoryScreen inventaire, List<AbstractWidget> boutons) {
		AbstractContainerScreenAccessor acces = (AbstractContainerScreenAccessor) inventaire;
		int centre = acces.raccourcis$getLeftPos() + acces.raccourcis$getImageWidth() / 2;
		int haut = acces.raccourcis$getTopPos();
		int pas = BoutonIcone.TAILLE + ESPACE;
		int total = boutons.size();
		int lignes = (total + PAR_LIGNE - 1) / PAR_LIGNE;
		for (int i = 0; i < total; i++) {
			int ligne = i / PAR_LIGNE;
			int dansLigne = Math.min(PAR_LIGNE, total - ligne * PAR_LIGNE);
			int colonne = i % PAR_LIGNE;
			int debut = centre - (dansLigne * pas - ESPACE) / 2;
			AbstractWidget bouton = boutons.get(i);
			bouton.setX(debut + colonne * pas);
			bouton.setY(haut - (lignes - ligne) * pas - 2);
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
				connexion.sendCommand(commande);
			}
		} else {
			connexion.sendChat(texte);
		}
	}
}
