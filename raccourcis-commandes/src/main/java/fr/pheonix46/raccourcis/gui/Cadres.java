package fr.pheonix46.raccourcis.gui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;

/**
 * Le cadre sombre aux coins arrondis dessiné derrière la barre de raccourcis.
 * C'est un élément d'écran inerte : il ne reçoit ni clic ni focus.
 */
public class Cadres extends AbstractWidget {
	private static final int FOND = 0xD80E1016;
	private static final int BORD = 0xFF2C313C;
	private static final int OMBRE = 0x50000000;

	/** Position x du séparateur entre raccourcis et outils, ou -1. */
	private int separateurX = -1;
	private int separateurY;

	public Cadres() {
		super(0, 0, 0, 0, Component.empty());
		this.active = false;
	}

	public void entourer(int gauche, int haut, int droite, int bas, int marge) {
		setX(gauche - marge);
		setY(haut - marge);
		setWidth(droite - gauche + 2 * marge);
		setHeight(bas - haut + 2 * marge);
	}

	public void separateur(int x, int y) {
		this.separateurX = x;
		this.separateurY = y;
	}

	/** Rectangle à coins arrondis (un pixel coupé à chaque coin) avec une bordure. */
	static void arrondi(GuiGraphicsExtractor g, int x, int y, int w, int h, int fond, int bord) {
		g.fill(x + 1, y + 1, x + w - 1, y + h - 1, fond);
		g.fill(x + 1, y, x + w - 1, y + 1, bord);
		g.fill(x + 1, y + h - 1, x + w - 1, y + h, bord);
		g.fill(x, y + 1, x + 1, y + h - 1, bord);
		g.fill(x + w - 1, y + 1, x + w, y + h - 1, bord);
	}

	@Override
	protected void extractWidgetRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
		int x = getX();
		int y = getY();
		int w = getWidth();
		int h = getHeight();
		if (w <= 0 || h <= 0) {
			return;
		}
		// Ombre portée, panneau, puis liseré bleu en haut.
		g.fill(x + 2, y + h, x + w, y + h + 2, OMBRE);
		g.fill(x + w, y + 2, x + w + 2, y + h, OMBRE);
		arrondi(g, x, y, w, h, FOND, BORD);
		g.fill(x + 3, y + 1, x + w - 3, y + 2, BoutonModerne.ACCENT);
		if (separateurX >= 0) {
			g.fill(separateurX, separateurY + 3, separateurX + 1, separateurY + BoutonModerne.TAILLE - 3, 0xFF3A404D);
		}
	}

	@Override
	public boolean isMouseOver(double x, double y) {
		return false;
	}

	@Override
	public net.minecraft.client.gui.ComponentPath nextFocusPath(net.minecraft.client.gui.navigation.FocusNavigationEvent event) {
		return null;
	}

	@Override
	protected void updateWidgetNarration(NarrationElementOutput sortie) {
	}
}
