package fr.raccourcis.gui;

import fr.raccourcis.Langue;
import fr.raccourcis.chat.EcranChat;
import fr.raccourcis.entites.EcranEntites;
import fr.raccourcis.navigateur.EcranReglagesNavigateur;
import fr.raccourcis.scoreboard.EcranScoreboard;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Base des réglages du mod : un seul écran, avec des onglets en haut (Raccourcis, Barre et tri,
 * Entités, Scoreboard, Chat, Navigateur). Ouvert depuis le bouton réglages (comparateur) de l'inventaire ou depuis Mod Menu.
 */
public abstract class EcranModerne extends Screen {
	/** Haut de la zone sous les onglets. */
	protected static final int HAUT = 38;
	protected static final int ACCENT = BoutonModerne.ACCENT;
	protected static final int GRIS = 0xFF8A919C;
	protected static final int BLANC = 0xFFFFFFFF;
	private static final int HAUTEUR_ENTETE = 30;

	public enum Onglet {
		RACCOURCIS("Raccourcis", "Shortcuts"), BARRE("Barre et tri", "Bar & sorting"), ENTITES("Entités", "Entities"),
		SCOREBOARD("Scoreboard", "Scoreboard"), CHAT("Chat", "Chat"), NAVIGATEUR("Navigateur", "Browser");

		private final String nomFr;
		private final String nomEn;

		Onglet(String fr, String en) {
			this.nomFr = fr;
			this.nomEn = en;
		}

		public String nom() {
			return Langue.t(nomFr, nomEn);
		}
	}

	/** Le dernier onglet ouvert, pour y revenir directement. */
	private static Onglet dernier = Onglet.RACCOURCIS;

	protected final Screen parent;
	private final Onglet onglet;

	protected EcranModerne(Onglet onglet, Screen parent) {
		super(Component.literal(onglet.nom()));
		this.onglet = onglet;
		this.parent = parent;
		dernier = onglet;
	}

	/** Ouvre les réglages sur le dernier onglet utilisé. */
	public static Screen ouvrir(Screen parent) {
		return creer(dernier, parent);
	}

	public static Screen creer(Onglet onglet, Screen parent) {
		return switch (onglet) {
			case RACCOURCIS -> new EcranConfiguration(parent);
			case BARRE -> new EcranBarre(parent);
			case ENTITES -> new EcranEntites(parent);
			case SCOREBOARD -> new EcranScoreboard(parent);
			case CHAT -> new EcranChat(parent);
			case NAVIGATEUR -> new EcranReglagesNavigateur(parent);
		};
	}

	@Override
	protected final void init() {
		Onglet[] onglets = Onglet.values();
		int[] largeurs = new int[onglets.length];
		int total = -4;
		for (int i = 0; i < onglets.length; i++) {
			largeurs[i] = Math.max(70, this.font.width(onglets[i].nom()) + 20);
			total += largeurs[i] + 4;
		}
		int x = (this.width - total) / 2;
		for (int i = 0; i < onglets.length; i++) {
			Onglet o = onglets[i];
			BoutonModerne b = BoutonModerne.texte(Component.literal(o.nom()), largeurs[i], btn -> {
				if (o != onglet) {
					enregistrer();
					this.minecraft.gui.setScreen(creer(o, parent));
				}
			});
			b.setSelectionne(o == onglet);
			b.setX(x);
			b.setY(5);
			addRenderableWidget(b);
			x += largeurs[i] + 4;
		}
		initContenu();
	}

	/** Les éléments propres à l'onglet. */
	protected abstract void initContenu();

	/** Appelé en quittant l'onglet (autre onglet, Terminé, Échap) : enregistrer ce qui ne l'est pas encore. */
	protected void enregistrer() {
	}

	/** Bouton « Terminé » : enregistre et revient à l'écran d'origine. */
	protected BoutonModerne boutonTermine(int x, int y, int largeur) {
		BoutonModerne b = BoutonModerne.texte(Component.literal(Langue.t("Terminé", "Done")), largeur, btn -> onClose());
		b.setX(x);
		b.setY(y);
		return addRenderableWidget(b);
	}

	/** Revient sans enregistrer (bouton « Annuler »). */
	protected void quitterSansEnregistrer() {
		this.minecraft.gui.setScreen(parent);
	}

	@Override
	public void onClose() {
		enregistrer();
		this.minecraft.gui.setScreen(parent);
	}

	/** Fond du jeu flouté par défaut ; un onglet peut préférer voir le jeu net (placement du scoreboard). */
	protected boolean fondNet() {
		return false;
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
		if (fondNet() && this.minecraft.level != null) {
			g.fill(0, 0, this.width, this.height, 0x30000000);
		} else {
			super.extractBackground(g, mouseX, mouseY, partialTick);
			g.fill(0, 0, this.width, this.height, 0x50080A0E);
		}
		// Bandeau des onglets.
		g.fill(0, 0, this.width, HAUTEUR_ENTETE, 0xF20E1016);
		g.fill(0, HAUTEUR_ENTETE, this.width, HAUTEUR_ENTETE + 1, 0xFF2C313C);
		g.fill(0, HAUTEUR_ENTETE - 1, this.width, HAUTEUR_ENTETE, 0x406CB6FF);
		if (this.width >= 520) {
			g.text(this.font, Langue.t("⚙ Réglages", "⚙ Settings"), 8, 11, ACCENT);
		}
	}

	/** Panneau sombre aux coins arrondis, avec le liseré bleu en haut. */
	protected static void panneau(GuiGraphicsExtractor g, int x, int y, int w, int h) {
		Cadres.arrondi(g, x, y, w, h, 0xC00E1016, 0xFF2C313C);
		g.fill(x + 3, y + 1, x + w - 3, y + 2, ACCENT);
	}

	/** Titre de section, en gris clair avec un petit trait bleu à gauche. */
	protected void section(GuiGraphicsExtractor g, String texte, int x, int y) {
		g.fill(x, y, x + 2, y + 8, ACCENT);
		g.text(this.font, texte, x + 6, y, 0xFFD8DEE9);
	}
}
