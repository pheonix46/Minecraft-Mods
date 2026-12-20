package fr.raccourcis.entites;

import fr.raccourcis.Langue;
import com.mojang.blaze3d.platform.InputConstants;
import fr.raccourcis.gui.BoutonModerne;
import fr.raccourcis.scoreboard.ScoreboardModerne.Cadre;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/**
 * Placement libre du compteur d'entités : on le fait glisser à la souris (il s'aimante aux bords
 * et au centre), la molette change sa taille. Le jeu reste visible, sans flou.
 */
public class EcranPlacementEntites extends Screen {
	private static final int AIMANT = 6;
	private static final int BORD = 4;
	private static final int ACCENT = 0xFF6CB6FF;

	private final Screen parent;
	private boolean glisse;
	private double decalX;
	private double decalY;
	private boolean guideV;
	private boolean guideH;

	public EcranPlacementEntites(Screen parent) {
		super(Component.literal(Langue.t("Placer le compteur d'entités", "Place the entity counter")));
		this.parent = parent;
	}

	@Override
	protected void init() {
		BoutonModerne origine = BoutonModerne.texte(Component.literal(Langue.t("Position d'origine", "Default position")), 0, b -> EntitesConfig.positionParDefaut());
		origine.setTooltip(Tooltip.create(Component.literal(Langue.t("Remettre le compteur en haut à gauche, à sa taille normale.", "Put the counter back at the top left, at its normal size."))));
		BoutonModerne termine = BoutonModerne.texte(Component.literal(Langue.t("Terminé", "Done")), 70, b -> onClose());
		int total = origine.getWidth() + 4 + termine.getWidth();
		int x = (this.width - total) / 2;
		origine.setX(x);
		origine.setY(6);
		termine.setX(x + origine.getWidth() + 4);
		termine.setY(6);
		addRenderableWidget(origine);
		addRenderableWidget(termine);
	}

	private Cadre cadre() {
		return CompteurEntites.cadre(this.width, this.height, CompteurEntites.panneau());
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	/** Pas de flou : on voit le jeu, pour placer le compteur au bon endroit. */
	@Override
	public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
		if (this.minecraft.level != null) {
			g.fill(0, 0, this.width, this.height, 0x30000000);
		} else {
			super.extractBackground(g, mouseX, mouseY, partialTick);
		}
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClic) {
		if (super.mouseClicked(event, doubleClic)) {
			return true;
		}
		if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
			Cadre cadre = cadre();
			if (cadre.contient(event.x(), event.y())) {
				glisse = true;
				decalX = event.x() - cadre.x();
				decalY = event.y() - cadre.y();
				return true;
			}
		}
		return false;
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		if (!glisse) {
			return super.mouseDragged(event, dx, dy);
		}
		Cadre cadre = cadre();
		int libreX = Math.max(0, this.width - cadre.largeur() - 2 * BORD);
		int libreY = Math.max(0, this.height - cadre.hauteur() - 2 * BORD);
		// Position du panneau, comptée depuis la marge de 4 px.
		double x = Math.max(0, Math.min(libreX, event.x() - decalX - BORD));
		double y = Math.max(0, Math.min(libreY, event.y() - decalY - BORD));
		guideV = false;
		guideH = false;
		if (x < AIMANT) {
			x = 0;
		} else if (libreX - x < AIMANT) {
			x = libreX;
		} else if (Math.abs(BORD + x + cadre.largeur() / 2.0 - this.width / 2.0) < AIMANT) {
			x = this.width / 2.0 - cadre.largeur() / 2.0 - BORD;
			guideV = true;
		}
		if (y < AIMANT) {
			y = 0;
		} else if (libreY - y < AIMANT) {
			y = libreY;
		} else if (Math.abs(BORD + y + cadre.hauteur() / 2.0 - this.height / 2.0) < AIMANT) {
			y = this.height / 2.0 - cadre.hauteur() / 2.0 - BORD;
			guideH = true;
		}
		EntitesConfig.definirPosition(libreX == 0 ? 0 : (float) (x / libreX), libreY == 0 ? 0 : (float) (y / libreY));
		return true;
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		if (glisse) {
			glisse = false;
			guideV = false;
			guideH = false;
			EntitesConfig.sauvegarder();
			return true;
		}
		return super.mouseReleased(event);
	}

	@Override
	public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
		if (vertical != 0 && cadre().contient(x, y)) {
			// Le jeu regroupe parfois plusieurs crans de molette en un seul événement : 5 % par cran.
			float crans = (float) Math.max(-5, Math.min(5, vertical));
			EntitesConfig.definirTaille(EntitesConfig.taille() + crans * 0.05f);
			EntitesConfig.sauvegarder();
			return true;
		}
		return super.mouseScrolled(x, y, horizontal, vertical);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
		super.extractRenderState(g, mouseX, mouseY, partialTick);
		if (guideV) {
			g.fill(this.width / 2, 0, this.width / 2 + 1, this.height, 0x806CB6FF);
		}
		if (guideH) {
			g.fill(0, this.height / 2, this.width, this.height / 2 + 1, 0x806CB6FF);
		}
		CompteurEntites.Panneau p = CompteurEntites.panneau();
		Cadre cadre = CompteurEntites.cadre(this.width, this.height, p);
		CompteurEntites.dessinerPanneau(g, p, cadre, glisse || cadre.contient(mouseX, mouseY));

		String aide = Langue.t("Glissez le compteur pour le placer · Molette sur le compteur : taille (", "Drag the counter to place it · Scroll on the counter: size (")
				+ Math.round(EntitesConfig.taille() * 100) + " %)";
		if (!EntitesConfig.affiche()) {
			aide = Langue.t("Compteur masqué en jeu (touche J) · ", "Counter hidden in game (J key) · ") + aide;
		}
		int largeur = this.font.width(aide) + 12;
		int x = (this.width - largeur) / 2;
		int y = this.height - 22;
		g.fill(x, y, x + largeur, y + 16, 0xC00E1016);
		g.fill(x, y, x + largeur, y + 1, ACCENT);
		g.centeredText(this.font, aide, this.width / 2, y + 5, 0xFFD8DEE9);
	}

	@Override
	public void onClose() {
		EntitesConfig.sauvegarder();
		this.minecraft.gui.setScreen(parent);
	}
}
