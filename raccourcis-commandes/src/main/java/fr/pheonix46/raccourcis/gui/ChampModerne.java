package fr.pheonix46.raccourcis.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

/** Champ de texte au style de la barre : fond sombre, coins arrondis, liseré bleu quand on écrit. */
public class ChampModerne extends EditBox {
	public ChampModerne(int x, int y, int largeur, int hauteur, Component nom) {
		super(Minecraft.getInstance().font, x, y, largeur, hauteur, nom);
		setTextColor(0xFFE6EAF0);
		setTextColorUneditable(0xFF6A6F7A);
	}

	/**
	 * Le jeu ne dessine son cadre en relief que si le champ a une bordure : on la cache ici, tout en
	 * gardant la marge intérieure du texte (qui, elle, dépend du champ « bordered » resté vrai).
	 */
	@Override
	public boolean isBordered() {
		return false;
	}

	@Override
	public void extractWidgetRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
		if (!isVisible()) {
			return;
		}
		int x = getX();
		int y = getY();
		int w = getWidth();
		int h = getHeight();
		boolean focus = isFocused();
		boolean survol = isHovered();
		Cadres.arrondi(g, x, y, w, h, focus ? 0xF0161A22 : 0xE0121419, focus ? BoutonModerne.ACCENT : survol ? 0xFF4A5262 : 0xFF2C313C);
		if (focus) {
			g.fill(x + 2, y + h - 2, x + w - 2, y + h - 1, BoutonModerne.ACCENT);
		}
		super.extractWidgetRenderState(g, mouseX, mouseY, partialTick);
	}
}
