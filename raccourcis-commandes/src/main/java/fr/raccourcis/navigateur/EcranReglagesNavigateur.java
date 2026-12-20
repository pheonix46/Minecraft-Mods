package fr.raccourcis.navigateur;

import fr.raccourcis.Langue;
import fr.raccourcis.gui.BoutonModerne;
import fr.raccourcis.gui.EcranModerne;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.List;

/** Onglet « Navigateur » des réglages : activer, bouton des liens, zoom, favoris. */
public class EcranReglagesNavigateur extends EcranModerne {
	private static final int ROUGE = 0xFFFF6B6B;
	private static final int VERT = 0xFF7BD88F;

	private int x0;
	private int largeur;
	private int yFavoris;

	public EcranReglagesNavigateur(Screen parent) {
		super(Onglet.NAVIGATEUR, parent);
	}

	@Override
	protected void initContenu() {
		largeur = Math.min(this.width - 20, 400);
		x0 = (this.width - largeur) / 2;
		int col = (largeur - 4) / 2;
		boolean mcef = Navigateur.mcefInstallee();

		int y = HAUT + 34;
		option(0, y, col, Langue.t("Navigateur : ", "Browser: ") + (NavigateurConfig.active() ? Langue.t("Activé", "On") : Langue.t("Désactivé", "Off")),
				Component.literal(Langue.t("Touche N (modifiable dans Contrôles) : un navigateur web dans le jeu, pour consulter un wiki sans quitter Minecraft.",
						"N key (can be changed in Controls): a web browser inside the game, to read a wiki without leaving Minecraft.")),
				NavigateurConfig::basculerActive).active = mcef;
		option(1, y, col, Langue.t("Liens du chat : ", "Chat links: ") + (NavigateurConfig.boutonLiens() ? Langue.t("Bouton « Ouvrir dans le jeu »", "\"Open in game\" button") : Langue.t("Navigateur habituel", "Usual browser")),
				Component.literal(Langue.t("Ajoute « Ouvrir dans le jeu » à la fenêtre qui s'affiche quand on clique sur un lien.",
						"Adds \"Open in game\" to the window shown when you click a link.")),
				NavigateurConfig::basculerBoutonLiens).active = mcef && NavigateurConfig.active();
		y += 24;
		double z = NavigateurConfig.zoomManuel();
		option(0, y, col, Langue.t("Zoom des pages : ", "Page zoom: ") + (z <= 0 ? "Auto" : Math.round(z * 100) + " %"),
				Component.literal(Langue.t("Auto : selon la taille de l'interface du jeu. Les boutons − et + du navigateur le changent aussi.",
						"Auto: based on the game's GUI scale. The browser's − and + buttons change it too.")),
				NavigateurConfig::zoomSuivant).active = mcef && NavigateurConfig.active();
		BoutonModerne ouvrir = BoutonModerne.texte(Component.literal(Langue.t("Ouvrir le navigateur", "Open the browser")), col, b -> {
			if (!Navigateur.ouvrir(null)) {
				rebuildWidgets();
			}
		});
		ouvrir.setX(x0 + col + 4);
		ouvrir.setY(y);
		ouvrir.active = Navigateur.disponible();
		addRenderableWidget(ouvrir);

		yFavoris = y + 34;
		y = yFavoris + 14;
		List<NavigateurConfig.Favori> favoris = NavigateurConfig.favoris();
		int max = Math.max(1, (this.height - 40 - y) / 22);
		for (int i = 0; i < favoris.size() && i < max; i++) {
			int index = i;
			BoutonModerne retirer = BoutonModerne.texte(Component.literal("×"), 20, b -> {
				NavigateurConfig.retirerFavori(index);
				rebuildWidgets();
			});
			retirer.setX(x0 + largeur - 20);
			retirer.setY(y + i * 22);
			retirer.setTooltip(Tooltip.create(Component.literal(Langue.t("Retirer ce favori", "Remove this favorite"))));
			addRenderableWidget(retirer);
		}

		boutonTermine(x0 + largeur - 90, this.height - 30, 90);
	}

	private BoutonModerne option(int colonne, int y, int largeurCol, String texte, Component aide, Runnable action) {
		BoutonModerne bouton = BoutonModerne.texte(Component.literal(texte), largeurCol, b -> {
			action.run();
			rebuildWidgets();
		});
		bouton.setX(x0 + colonne * (largeurCol + 4));
		bouton.setY(y);
		bouton.setTooltip(Tooltip.create(aide));
		return addRenderableWidget(bouton);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
		super.extractRenderState(g, mouseX, mouseY, partialTick);
		section(g, Langue.t("Navigateur dans le jeu", "In-game browser"), x0, HAUT);
		if (Navigateur.mcefInstallee()) {
			g.text(this.font, Langue.t("✔ MCEF Modern installée. Chromium (environ 360 Mo) est téléchargé à la première ouverture.",
					"✔ MCEF Modern installed. Chromium (about 360 MB) is downloaded the first time you open it."), x0, HAUT + 16, VERT);
		} else {
			g.text(this.font, Langue.t("✖ MCEF Modern n'est pas installée : ajoutez-la au dossier mods pour utiliser le navigateur.",
					"✖ MCEF Modern is not installed: add it to the mods folder to use the browser."), x0, HAUT + 16, ROUGE);
		}
		section(g, Langue.t("Favoris", "Favorites"), x0, yFavoris);
		List<NavigateurConfig.Favori> favoris = NavigateurConfig.favoris();
		int y = yFavoris + 14;
		int max = Math.max(1, (this.height - 40 - y) / 22);
		if (favoris.isEmpty()) {
			g.text(this.font, Langue.t("Aucun favori : ajoutez-en avec le bouton ☆ du navigateur.",
					"No favorites: add some with the browser's ☆ button."), x0, y + 6, GRIS);
		}
		for (int i = 0; i < favoris.size() && i < max; i++) {
			NavigateurConfig.Favori f = favoris.get(i);
			int ly = y + i * 22;
			g.fill(x0, ly, x0 + largeur - 24, ly + 20, 0x80101218);
			g.text(this.font, f.nom, x0 + 6, ly + 6, BLANC);
			String adresse = f.adresse;
			int place = largeur - 40 - this.font.width(f.nom) - 16;
			if (this.font.width(adresse) > place) {
				adresse = this.font.plainSubstrByWidth(adresse, Math.max(0, place - 8)) + "…";
			}
			g.text(this.font, adresse, x0 + 16 + this.font.width(f.nom), ly + 6, GRIS);
		}
	}
}
