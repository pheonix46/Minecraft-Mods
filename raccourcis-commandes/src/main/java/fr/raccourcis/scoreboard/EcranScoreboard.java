package fr.raccourcis.scoreboard;

import fr.raccourcis.Langue;
import com.mojang.blaze3d.platform.InputConstants;
import fr.raccourcis.gui.BoutonModerne;
import fr.raccourcis.gui.EcranModerne;
import fr.raccourcis.scoreboard.ScoreboardModerne.Cadre;
import fr.raccourcis.scoreboard.ScoreboardModerne.Contenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Réglages du scoreboard et placement libre : on fait glisser le tableau à la souris
 * (il s'aimante aux bords et au centre), la molette change sa taille.
 */
public class EcranScoreboard extends EcranModerne {
	private static final int AIMANT = 6;

	private boolean glisse;
	private double decalX;
	private double decalY;
	private boolean guideV;
	private boolean guideH;

	public EcranScoreboard(Screen parent) {
		super(Onglet.SCOREBOARD, parent);
	}

	@Override
	protected void initContenu() {
		List<BoutonModerne> barre = new ArrayList<>();
		barre.add(option(Langue.t("Style : ", "Style: ") + ScoreboardConfig.style().nom(),
				Langue.t("Moderne : le style de la barre, placement libre.\nD'origine : le tableau normal du jeu.\nMasqué : aucun tableau.", "Modern: the bar's style, free placement.\nVanilla: the game's normal scoreboard.\nHidden: no scoreboard."),
				ScoreboardConfig::styleSuivant));
		if (ScoreboardConfig.style() == ScoreboardConfig.Style.MODERNE) {
			barre.add(option(Langue.t("Fond : ", "Background: ") + ScoreboardConfig.fond().nom(), Langue.t("Opacité du fond du tableau.", "Opacity of the scoreboard background."), ScoreboardConfig::fondSuivant));
			barre.add(option(Langue.t("Nombres : ", "Numbers: ") + (ScoreboardConfig.nombres() ? Langue.t("Oui", "Yes") : Langue.t("Non", "No")),
					Langue.t("Afficher les nombres (en rouge) à droite des lignes.", "Show the (red) numbers to the right of the lines."), ScoreboardConfig::basculerNombres));
			barre.add(option(Langue.t("Position d'origine", "Default position"), Langue.t("Remettre le tableau à droite, au milieu, à sa taille normale.", "Put the scoreboard back on the right, in the middle, at its normal size."),
					ScoreboardConfig::positionParDefaut));
		}
		BoutonModerne termine = BoutonModerne.texte(Component.literal(Langue.t("Terminé", "Done")), 70, b -> onClose());
		barre.add(termine);

		int total = -4;
		for (BoutonModerne b : barre) {
			total += b.getWidth() + 4;
		}
		int x = (this.width - total) / 2;
		for (BoutonModerne b : barre) {
			b.setX(x);
			b.setY(HAUT);
			x += b.getWidth() + 4;
			addRenderableWidget(b);
		}
	}

	private BoutonModerne option(String texte, String aide, Runnable action) {
		BoutonModerne bouton = BoutonModerne.texte(Component.literal(texte), 0, b -> {
			action.run();
			rebuildWidgets();
		});
		bouton.setTooltip(Tooltip.create(Component.literal(aide)));
		return bouton;
	}

	private boolean moderne() {
		return ScoreboardConfig.style() == ScoreboardConfig.Style.MODERNE;
	}

	private Contenu contenu() {
		Contenu c = ScoreboardModerne.contenuActuel();
		return c != null ? c : ScoreboardModerne.exemple();
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	/** Pas de flou : on voit le jeu, pour placer le tableau au bon endroit. */
	@Override
	protected boolean fondNet() {
		return true;
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClic) {
		if (super.mouseClicked(event, doubleClic)) {
			return true;
		}
		if (moderne() && event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
			Cadre cadre = ScoreboardModerne.cadre(this.width, this.height, contenu());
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
		Cadre cadre = ScoreboardModerne.cadre(this.width, this.height, contenu());
		int libreX = Math.max(0, this.width - cadre.largeur());
		int libreY = Math.max(0, this.height - cadre.hauteur());
		double x = Math.max(0, Math.min(libreX, event.x() - decalX));
		double y = Math.max(0, Math.min(libreY, event.y() - decalY));
		// Aimantation aux bords et au centre de l'écran.
		guideV = false;
		guideH = false;
		if (x < AIMANT) {
			x = 0;
		} else if (libreX - x < AIMANT) {
			x = libreX;
		} else if (Math.abs(x + cadre.largeur() / 2.0 - this.width / 2.0) < AIMANT) {
			x = this.width / 2.0 - cadre.largeur() / 2.0;
			guideV = true;
		}
		if (y < AIMANT) {
			y = 0;
		} else if (libreY - y < AIMANT) {
			y = libreY;
		} else if (Math.abs(y + cadre.hauteur() / 2.0 - this.height / 2.0) < AIMANT) {
			y = this.height / 2.0 - cadre.hauteur() / 2.0;
			guideH = true;
		}
		ScoreboardConfig.definirPosition(libreX == 0 ? 0 : (float) (x / libreX), libreY == 0 ? 0 : (float) (y / libreY));
		return true;
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		if (glisse) {
			glisse = false;
			guideV = false;
			guideH = false;
			ScoreboardConfig.sauvegarder();
			return true;
		}
		return super.mouseReleased(event);
	}

	@Override
	public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
		if (moderne() && vertical != 0 && ScoreboardModerne.cadre(this.width, this.height, contenu()).contient(x, y)) {
			// Le jeu regroupe parfois plusieurs crans de molette en un seul événement : 5 % par cran.
			float crans = (float) Math.max(-5, Math.min(5, vertical));
			ScoreboardConfig.definirTaille(ScoreboardConfig.taille() + crans * 0.05f);
			ScoreboardConfig.sauvegarder();
			return true;
		}
		return super.mouseScrolled(x, y, horizontal, vertical);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
		super.extractRenderState(g, mouseX, mouseY, partialTick);
		String aide;
		if (moderne()) {
			if (guideV) {
				g.fill(this.width / 2, 0, this.width / 2 + 1, this.height, 0x806CB6FF);
			}
			if (guideH) {
				g.fill(0, this.height / 2, this.width, this.height / 2 + 1, 0x806CB6FF);
			}
			Contenu c = contenu();
			Cadre cadre = ScoreboardModerne.cadre(this.width, this.height, c);
			boolean survol = glisse || cadre.contient(mouseX, mouseY);
			ScoreboardModerne.dessiner(g, c, cadre, survol);
			aide = Langue.t("Glissez le tableau pour le placer · Molette sur le tableau : taille (", "Drag the scoreboard to place it · Scroll on it: size (")
					+ Math.round(ScoreboardConfig.taille() * 100) + " %)";
		} else if (ScoreboardConfig.style() == ScoreboardConfig.Style.ORIGINE) {
			aide = Langue.t("Style d'origine : le tableau du jeu, à sa place habituelle. Choisissez « Moderne » pour le déplacer.", "Vanilla style: the game's scoreboard, in its usual place. Choose \"Modern\" to move it.");
		} else {
			aide = Langue.t("Scoreboard masqué.", "Scoreboard hidden.");
		}
		int largeur = this.font.width(aide) + 12;
		int x = (this.width - largeur) / 2;
		int y = this.height - 22;
		g.fill(x, y, x + largeur, y + 16, 0xC00E1016);
		g.fill(x, y, x + largeur, y + 1, ACCENT);
		g.centeredText(this.font, aide, this.width / 2, y + 5, 0xFFD8DEE9);
	}

	@Override
	protected void enregistrer() {
		ScoreboardConfig.sauvegarder();
	}
}
