package fr.raccourcis.shulker;

import fr.raccourcis.Langue;
import fr.raccourcis.tri.TriConfig;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.core.NonNullList;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.Optional;

/** Données de l'aperçu (ce qui est dans la boîte) ; dessiné par {@link Grille}. */
public record ApercuShulker(NonNullList<ItemStack> cases, DyeColor couleur, boolean shulker, Shulkers.Resume resume,
		String noteEnder) implements TooltipComponent {
	private static final int CASE = 18;
	private static final int COLONNES = 9;

	/** L'aperçu à montrer pour cet objet, s'il contient quelque chose et si le réglage est actif. */
	public static Optional<TooltipComponent> pour(ItemStack pile) {
		if (!TriConfig.apercuShulker() || pile.isEmpty()) {
			return Optional.empty();
		}
		if (pile.is(Items.ENDER_CHEST)) {
			MemoireEnder.Souvenir souvenir = MemoireEnder.actuel();
			if (souvenir == null) {
				return Optional.empty();
			}
			return Optional.of(new ApercuShulker(souvenir.cases(), null, false, Shulkers.resume(souvenir.cases()),
					ilYa(souvenir.quand())));
		}
		if (Shulkers.vide(pile)) {
			return Optional.empty();
		}
		return Optional.of(new ApercuShulker(Shulkers.cases(pile), Shulkers.couleur(pile.getItem()), Shulkers.estShulker(pile),
				Shulkers.resume(pile), null));
	}

	/** Résumé sous la grille, par exemple « 19/27 cases · 1 152 Pierre » ou « 4 sortes, surtout Pierre ». */
	private String texteResume() {
		if (resume.vide()) {
			return Langue.t("Vide", "Empty");
		}
		String debut = resume.casesOccupees() + "/" + resume.cases() + Langue.t(" cases · ", " slots · ");
		String nom = new ItemStack(resume.principal()).getHoverName().getString();
		return resume.pure()
				? debut + nombre(resume.totalPrincipal()) + " " + nom
				: debut + resume.sortes() + Langue.t(" sortes, surtout ", " kinds, mostly ") + nom;
	}

	/** « Vu il y a 5 min » : depuis quand le contenu du coffre de l'Ender est connu. */
	private static String ilYa(long quand) {
		long minutes = Math.max(0, (System.currentTimeMillis() - quand) / 60000);
		if (minutes < 1) {
			return Langue.t("Vu à l'instant", "Seen just now");
		}
		if (minutes < 60) {
			return Langue.t("Vu il y a " + minutes + " min", "Seen " + minutes + " min ago");
		}
		long heures = minutes / 60;
		if (heures < 48) {
			return Langue.t("Vu il y a " + heures + " h", "Seen " + heures + " h ago");
		}
		return Langue.t("Vu il y a " + heures / 24 + " jours", "Seen " + heures / 24 + " days ago");
	}

	/** 1152 → « 1 152 » (espace simple : la police du jeu n'a pas l'espace fine). */
	private static String nombre(int n) {
		String brut = Integer.toString(n);
		StringBuilder texte = new StringBuilder();
		for (int i = 0; i < brut.length(); i++) {
			if (i > 0 && (brut.length() - i) % 3 == 0) {
				texte.append(' ');
			}
			texte.append(brut.charAt(i));
		}
		return texte.toString();
	}

	/** Mélange deux couleurs RGB : {@code part} de la seconde. */
	private static int melange(int a, int b, float part) {
		int r = Math.round(((a >> 16) & 255) * (1 - part) + ((b >> 16) & 255) * part);
		int v = Math.round(((a >> 8) & 255) * (1 - part) + ((b >> 8) & 255) * part);
		int bl = Math.round((a & 255) * (1 - part) + (b & 255) * part);
		return (r << 16) | (v << 8) | bl;
	}

	/** Les teintes très sombres (noir, gris) sont éclaircies pour que le contour reste visible. */
	private static int eclaircir(int c) {
		float lum = (0.299f * ((c >> 16) & 255) + 0.587f * ((c >> 8) & 255) + 0.114f * (c & 255)) / 255f;
		return lum < 0.4f ? melange(c, 0xFFFFFF, 0.45f) : c;
	}

	/** La grille dans l'infobulle : 9 colonnes, une case par emplacement, avec la quantité. */
	public static final class Grille implements ClientTooltipComponent {
		private final ApercuShulker apercu;

		public Grille(ApercuShulker apercu) {
			this.apercu = apercu;
		}

		/** Cadre d'infobulle de la couleur de la boîte (textures du mod), ou null pour un autre conteneur. */
		public Identifier style() {
			if (!apercu.shulker()) {
				return null;
			}
			String nom = apercu.couleur() == null ? "shulker" : apercu.couleur().getSerializedName();
			return Identifier.fromNamespaceAndPath("raccourcis", "shulker_" + nom);
		}

		private int lignes() {
			return (apercu.cases().size() + COLONNES - 1) / COLONNES;
		}

		@Override
		public int getHeight(Font police) {
			return lignes() * CASE + 6 + 11 + (apercu.noteEnder() != null ? 10 : 0);
		}

		@Override
		public int getWidth(Font police) {
			int texte = Math.max(police.width(apercu.texteResume()),
					apercu.noteEnder() != null ? police.width(apercu.noteEnder()) : 0);
			return Math.max(COLONNES * CASE + 2, texte);
		}

		@Override
		public void extractImage(Font police, int x, int y, int largeur, int hauteur, GuiGraphicsExtractor g) {
			int w = COLONNES * CASE + 2;
			int h = lignes() * CASE + 2;
			int teinte = apercu.couleur() != null ? apercu.couleur().getTextureDiffuseColor() & 0xFFFFFF
					: apercu.shulker() ? 0x976997 : apercu.noteEnder() != null ? 0x2A8C7E : 0x6C7480;
			// Fond et contour de la couleur de la boîte ; cases sombres teintées de la même couleur.
			g.fill(x, y, x + w, y + h, 0xFF000000 | melange(teinte, 0x000000, 0.55f));
			g.fill(x, y, x + w, y + 1, 0xFF000000 | eclaircir(teinte));
			g.fill(x, y + h - 1, x + w, y + h, 0xFF000000 | eclaircir(teinte));
			g.fill(x, y, x + 1, y + h, 0xFF000000 | eclaircir(teinte));
			g.fill(x + w - 1, y, x + w, y + h, 0xFF000000 | eclaircir(teinte));
			int caseFond = 0xFF000000 | melange(teinte, 0x101218, 0.8f);
			g.text(police, apercu.texteResume(), x, y + h + 3, 0xFFC8CDD6);
			if (apercu.noteEnder() != null) {
				g.text(police, apercu.noteEnder(), x, y + h + 13, 0xFF8FA3B5);
			}
			for (int i = 0; i < apercu.cases().size(); i++) {
				int cx = x + 1 + (i % COLONNES) * CASE;
				int cy = y + 1 + (i / COLONNES) * CASE;
				g.fill(cx + 1, cy + 1, cx + CASE - 1, cy + CASE - 1, caseFond);
				ItemStack pile = apercu.cases().get(i);
				if (!pile.isEmpty()) {
					g.item(pile, cx + 1, cy + 1);
					g.itemDecorations(police, pile, cx + 1, cy + 1);
				}
			}
		}
	}
}
