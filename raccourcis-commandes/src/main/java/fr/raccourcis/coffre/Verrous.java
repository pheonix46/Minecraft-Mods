package fr.raccourcis.coffre;

import com.mojang.blaze3d.platform.InputConstants;
import fr.raccourcis.Langue;
import fr.raccourcis.entites.CompteurEntites;
import fr.raccourcis.mixin.AbstractContainerScreenAccessor;
import fr.raccourcis.tri.TriConfig;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/**
 * Cases verrouillées : touche V (réglable) sur une case de l'inventaire pour la verrouiller ou la
 * déverrouiller. Le tri et le dépôt ne touchent jamais une case verrouillée ; un cadenas la signale.
 */
public final class Verrous {
	private static KeyMapping touche;

	private Verrous() {
	}

	public static void enregistrer() {
		touche = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.raccourcis.verrou",
				InputConstants.Type.KEYBOARD, InputConstants.KEY_V, CompteurEntites.categorie()));
	}

	/** À appeler à l'ouverture de chaque écran avec un inventaire (inventaire, coffres…). */
	public static void installer(AbstractContainerScreen<?> ecran) {
		ScreenKeyboardEvents.allowKeyPress(ecran).register((s, evenement) -> {
			if (!touche.matches(evenement)) {
				return true;
			}
			Slot slot = ((AbstractContainerScreenAccessor) ecran).raccourcis$getHoveredSlot();
			if (slot == null || !(slot.container instanceof Inventory) || slot.getContainerSlot() >= 36) {
				return true;
			}
			boolean verrouillee = TriConfig.basculerVerrou(slot.getContainerSlot());
			Minecraft minecraft = Minecraft.getInstance();
			if (minecraft.player != null) {
				minecraft.player.sendOverlayMessage(Component.literal(verrouillee
						? Langue.t("Case verrouillée : le tri et le dépôt n'y toucheront plus.",
								"Slot locked: sorting and deposit will leave it alone.")
						: Langue.t("Case déverrouillée.", "Slot unlocked.")));
			}
			return false;
		});
		ScreenEvents.afterExtract(ecran).register((s, g, x, y, delta) -> dessiner(ecran, g));
	}

	private static void dessiner(AbstractContainerScreen<?> ecran, GuiGraphicsExtractor g) {
		AbstractContainerScreenAccessor acces = (AbstractContainerScreenAccessor) ecran;
		boolean premier = true;
		for (Slot slot : ecran.getMenu().slots) {
			if (!(slot.container instanceof Inventory) || slot.getContainerSlot() >= 36
					|| !TriConfig.verrouillee(slot.getContainerSlot())) {
				continue;
			}
			if (premier) {
				g.nextStratum();
				premier = false;
			}
			int x = acces.raccourcis$getLeftPos() + slot.x;
			int y = acces.raccourcis$getTopPos() + slot.y;
			g.fill(x, y, x + 16, y + 16, 0x30E0564F);
			cadenas(g, x + 10, y);
		}
	}

	/** Petit cadenas de 6 × 7 pixels en haut à droite de la case. */
	private static void cadenas(GuiGraphicsExtractor g, int x, int y) {
		int anse = 0xFFD8DCE3;
		int corps = 0xFFF2C94C;
		int ombre = 0xFF3A2E10;
		g.fill(x + 1, y, x + 5, y + 1, anse);
		g.fill(x + 1, y + 1, x + 2, y + 3, anse);
		g.fill(x + 4, y + 1, x + 5, y + 3, anse);
		g.fill(x - 1, y + 2, x + 7, y + 8, ombre);
		g.fill(x, y + 3, x + 6, y + 7, corps);
		g.fill(x + 2, y + 4, x + 4, y + 6, ombre);
	}
}
