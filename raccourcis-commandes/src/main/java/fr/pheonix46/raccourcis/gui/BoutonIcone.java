package fr.pheonix46.raccourcis.gui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Un bouton carré de 20 × 20 qui affiche un objet du jeu au lieu d'un texte. */
public class BoutonIcone extends Button {
	public static final int TAILLE = 20;

	private final ItemStack icone;

	public BoutonIcone(int x, int y, ItemStack icone, Component nom, OnPress action) {
		super(x, y, TAILLE, TAILLE, nom, action, DEFAULT_NARRATION);
		this.icone = icone;
	}

	@Override
	protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		graphics.item(icone, getX() + 2, getY() + 2);
	}
}
