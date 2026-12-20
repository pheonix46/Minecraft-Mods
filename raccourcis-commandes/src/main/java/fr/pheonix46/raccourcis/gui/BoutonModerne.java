package fr.pheonix46.raccourcis.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * Bouton au style « moderne » : fond sombre plat, coins arrondis, liseré bleu et léger
 * soulèvement au survol. Affiche soit un objet du jeu, soit un court texte.
 */
public class BoutonModerne extends Button {
	public static final int TAILLE = 20;

	static final int ACCENT = 0xFF6CB6FF;
	static final int ROUGE = 0xFFE0564F;
	private static final int FOND = 0xE01C1F27;
	private static final int FOND_SURVOL = 0xF0313848;
	private static final int FOND_INACTIF = 0x90202228;
	private static final int BORD = 0xFF3A404D;

	private final ItemStack icone;
	private boolean alerte;
	private boolean selectionne;

	public BoutonModerne(int x, int y, int largeur, int hauteur, Component texte, ItemStack icone, OnPress action) {
		super(x, y, largeur, hauteur, texte, action, DEFAULT_NARRATION);
		this.icone = icone;
	}

	/** Bouton carré avec un objet du jeu comme icône. */
	public static BoutonModerne icone(ItemStack icone, Component nom, OnPress action) {
		return new BoutonModerne(0, 0, TAILLE, TAILLE, nom, icone, action);
	}

	/** Bouton avec un texte ; la largeur s'adapte au texte si elle vaut 0. */
	public static BoutonModerne texte(Component texte, int largeur, OnPress action) {
		int l = largeur > 0 ? largeur : Minecraft.getInstance().font.width(texte) + 12;
		return new BoutonModerne(0, 0, Math.max(TAILLE, l), TAILLE, texte, null, action);
	}

	/** Liseré rouge, par exemple pendant un tri (le bouton sert alors à l'arrêter). */
	public void setAlerte(boolean alerte) {
		this.alerte = alerte;
	}

	/** Onglet choisi : fond bleuté et trait bleu permanent. */
	public void setSelectionne(boolean selectionne) {
		this.selectionne = selectionne;
	}

	@Override
	protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		int x = getX();
		int y = getY();
		int w = getWidth();
		int h = getHeight();
		boolean survol = this.active && isHoveredOrFocused();

		int fond = selectionne ? 0xF0223349 : !this.active ? FOND_INACTIF : survol ? FOND_SURVOL : FOND;
		int bord = alerte ? ROUGE : survol || selectionne ? ACCENT : BORD;
		Cadres.arrondi(graphics, x, y, w, h, fond, bord);
		// Reflet discret en haut, et trait de couleur en bas au survol.
		graphics.fill(x + 2, y + 1, x + w - 2, y + 2, 0x14FFFFFF);
		if (survol || alerte || selectionne) {
			graphics.fill(x + 3, y + h - 2, x + w - 3, y + h - 1, alerte ? ROUGE : ACCENT);
		}

		int decalage = survol ? -1 : 0;
		if (icone != null) {
			graphics.item(icone, x + (w - 16) / 2, y + (h - 16) / 2 + decalage);
		} else {
			int couleur = !this.active ? 0xFF6A6F7A : survol || selectionne ? 0xFFFFFFFF : 0xFFD8DEE9;
			graphics.centeredText(Minecraft.getInstance().font, getMessage(), x + w / 2, y + (h - 8) / 2 + decalage, couleur);
		}
	}
}
