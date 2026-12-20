package fr.raccourcis.scoreboard;

import fr.raccourcis.Langue;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.numbers.NumberFormat;
import net.minecraft.network.chat.numbers.StyledFormat;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerScoreEntry;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Remplace l'affichage du scoreboard (le tableau à droite) : même contenu que le jeu
 * (texte et couleurs du serveur), mais dans le style de la barre et à la place choisie.
 */
public final class ScoreboardModerne {
	private static final int ACCENT = 0xFF6CB6FF;
	private static final int BORD = 0xFF2C313C;
	private static final int MARGE = 5;
	private static final int HAUTEUR_LIGNE = 10;
	/** Même ordre que le jeu : score décroissant, puis nom. */
	private static final Comparator<PlayerScoreEntry> ORDRE = Comparator.comparingInt(PlayerScoreEntry::value).reversed()
			.thenComparing(PlayerScoreEntry::owner, String.CASE_INSENSITIVE_ORDER);

	/** Contenu prêt à dessiner : un titre et des lignes (texte à gauche, score à droite). */
	public record Contenu(Component titre, List<Component> noms, List<Component> scores) {
	}

	/** Rectangle occupé à l'écran (en coordonnées d'interface). */
	public record Cadre(int x, int y, int largeur, int hauteur) {
		public boolean contient(double px, double py) {
			return px >= x && px < x + largeur && py >= y && py < y + hauteur;
		}
	}

	private ScoreboardModerne() {
	}

	public static void enregistrer() {
		HudElementRegistry.replaceElement(VanillaHudElements.SCOREBOARD, origine -> (g, temps) -> dessinerHud(origine, g, temps));
	}

	private static void dessinerHud(HudElement origine, GuiGraphicsExtractor g, DeltaTracker temps) {
		switch (ScoreboardConfig.style()) {
			case ORIGINE -> origine.extractRenderState(g, temps);
			case MASQUE -> {
			}
			case MODERNE -> {
				// L'écran de placement dessine lui-même le tableau (qu'on y fait glisser).
				if (Minecraft.getInstance().gui.screen() instanceof EcranScoreboard) {
					return;
				}
				Contenu contenu = contenuActuel();
				if (contenu != null) {
					dessiner(g, contenu, cadre(g.guiWidth(), g.guiHeight(), contenu), false);
				}
			}
		}
	}

	/** Le tableau affiché par le serveur, ou null s'il n'y en a pas. */
	public static Contenu contenuActuel() {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.level == null || minecraft.player == null) {
			return null;
		}
		Scoreboard tableau = minecraft.level.getScoreboard();
		Objective objectif = null;
		// Comme le jeu : d'abord le tableau propre à la couleur d'équipe du joueur, sinon le tableau commun.
		PlayerTeam equipe = tableau.getPlayersTeam(minecraft.player.getScoreboardName());
		if (equipe != null && equipe.getColor().isPresent()) {
			objectif = tableau.getDisplayObjective(equipe.getColor().get().displaySlot());
		}
		if (objectif == null) {
			objectif = tableau.getDisplayObjective(DisplaySlot.SIDEBAR);
		}
		if (objectif == null) {
			return null;
		}
		NumberFormat format = objectif.numberFormatOrDefault(StyledFormat.SIDEBAR_DEFAULT);
		List<Component> noms = new ArrayList<>();
		List<Component> scores = new ArrayList<>();
		tableau.listPlayerScores(objectif).stream()
				.filter(e -> !e.isHidden())
				.sorted(ORDRE)
				.limit(15)
				.forEach(e -> {
					noms.add(PlayerTeam.formatNameForTeam(tableau.getPlayersTeam(e.owner()), e.ownerName()));
					scores.add(e.formatValue(format));
				});
		return new Contenu(objectif.getDisplayName(), noms, scores);
	}

	/** Exemple affiché dans l'écran de placement quand le serveur n'envoie aucun tableau (en solo, par exemple). */
	public static Contenu exemple() {
		List<Component> noms = List.of(
				Component.literal(Langue.t("Argent : ", "Money: ")).append(Component.literal("1 250 $").withStyle(s -> s.withColor(0xF2C94C))),
				Component.literal(Langue.t("Grade : ", "Rank: ")).append(Component.literal(Langue.t("Membre", "Member")).withStyle(s -> s.withColor(0x7BD88F))),
				Component.literal(Langue.t("Joueurs : 42", "Players: 42")),
				Component.literal(""),
				Component.literal(Langue.t("(aperçu)", "(preview)")).withStyle(s -> s.withColor(0x8A919C)));
		List<Component> scores = new ArrayList<>();
		for (int i = 0; i < noms.size(); i++) {
			scores.add(Component.literal(String.valueOf(noms.size() - i)).withStyle(s -> s.withColor(0xFF5555)));
		}
		return new Contenu(Component.literal("Scoreboard"), noms, scores);
	}

	private static int largeurContenu(Font police, Contenu c) {
		int largeur = police.width(c.titre());
		for (int i = 0; i < c.noms().size(); i++) {
			int l = police.width(c.noms().get(i));
			if (ScoreboardConfig.nombres()) {
				int s = police.width(c.scores().get(i));
				if (s > 0) {
					l += 10 + s;
				}
			}
			largeur = Math.max(largeur, l);
		}
		return largeur;
	}

	/** Taille du tableau sans mise à l'échelle. */
	public static int largeurBrute(Contenu c) {
		return largeurContenu(Minecraft.getInstance().font, c) + 2 * MARGE;
	}

	public static int hauteurBrute(Contenu c) {
		return MARGE + 11 + 3 + c.noms().size() * HAUTEUR_LIGNE + MARGE - 1;
	}

	/** Où se trouve le tableau à l'écran avec la position et la taille enregistrées. */
	public static Cadre cadre(int largeurEcran, int hauteurEcran, Contenu c) {
		float echelle = ScoreboardConfig.taille();
		int w = Math.round(largeurBrute(c) * echelle);
		int h = Math.round(hauteurBrute(c) * echelle);
		int x = Math.round(ScoreboardConfig.x() * Math.max(0, largeurEcran - w));
		int y = Math.round(ScoreboardConfig.y() * Math.max(0, hauteurEcran - h));
		return new Cadre(x, y, w, h);
	}

	public static void dessiner(GuiGraphicsExtractor g, Contenu c, Cadre cadre, boolean surligne) {
		Font police = Minecraft.getInstance().font;
		float echelle = ScoreboardConfig.taille();
		int w = largeurBrute(c);
		int h = hauteurBrute(c);
		int fond = (ScoreboardConfig.fond().alpha << 24) | 0x0E1016;

		g.pose().pushMatrix();
		g.pose().translate(cadre.x(), cadre.y());
		g.pose().scale(echelle, echelle);
		int bord = surligne ? ACCENT : BORD;
		g.fill(1, 1, w - 1, h - 1, fond);
		g.fill(1, 0, w - 1, 1, bord);
		g.fill(1, h - 1, w - 1, h, bord);
		g.fill(0, 1, 1, h - 1, bord);
		g.fill(w - 1, 1, w, h - 1, bord);
		g.fill(3, 1, w - 3, 2, ACCENT);

		int y = MARGE;
		g.centeredText(police, c.titre(), w / 2, y, 0xFFFFFFFF);
		y += 11;
		g.fill(MARGE, y, w - MARGE, y + 1, 0x30FFFFFF);
		y += 3;
		for (int i = 0; i < c.noms().size(); i++) {
			g.text(police, c.noms().get(i), MARGE, y, 0xFFFFFFFF);
			if (ScoreboardConfig.nombres()) {
				Component score = c.scores().get(i);
				g.text(police, score, w - MARGE - police.width(score), y, 0xFFFFFFFF);
			}
			y += HAUTEUR_LIGNE;
		}
		g.pose().popMatrix();
	}
}
