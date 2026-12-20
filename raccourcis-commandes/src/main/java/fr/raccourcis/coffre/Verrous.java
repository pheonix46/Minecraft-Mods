package fr.raccourcis.coffre;

import com.mojang.blaze3d.platform.InputConstants;
import fr.raccourcis.Langue;
import fr.raccourcis.entites.CompteurEntites;
import fr.raccourcis.mixin.AbstractContainerScreenAccessor;
import fr.raccourcis.tri.TriConfig;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Cases verrouillées : touche V (réglable) sur une case de l'inventaire pour la verrouiller ou la
 * déverrouiller. Le tri et le dépôt ne touchent jamais une case verrouillée ; un cadenas la signale.
 */
public final class Verrous {
	private static KeyMapping touche;
	/** Écrans où les verrous sont affichés (oubliés tout seuls à leur fermeture). */
	private static final Set<AbstractContainerScreen<?>> ECRANS = Collections.newSetFromMap(new WeakHashMap<>());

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
						? Langue.t("Case verrouillée : le tri et le dépôt n'y toucheront plus, et son objet ne peut pas être jeté.",
								"Slot locked: sorting and deposit will leave it alone, and its item can't be dropped.")
						: Langue.t("Case déverrouillée.", "Slot unlocked.")));
			}
			return false;
		});
		ECRANS.add(ecran);
	}

	private static boolean concernee(AbstractContainerScreen<?> ecran, Slot slot) {
		return ECRANS.contains(ecran) && slot.container instanceof Inventory && slot.getContainerSlot() < 36
				&& TriConfig.verrouillee(slot.getContainerSlot());
	}

	/** Appelé avant le dessin de l'objet d'une case : un léger fond rouge, derrière l'objet. */
	public static void fond(AbstractContainerScreen<?> ecran, GuiGraphicsExtractor g, Slot slot) {
		if (concernee(ecran, slot)) {
			g.fill(slot.x, slot.y, slot.x + 16, slot.y + 16, 0x40E0564F);
		}
	}

	/** Appelé après l'objet, avant la quantité : le cadenas en haut à gauche, à cheval sur le bord de la case (loin de la barre d'usure et de la quantité). */
	public static void cadenas(AbstractContainerScreen<?> ecran, GuiGraphicsExtractor g, Slot slot) {
		if (concernee(ecran, slot)) {
			cadenas(g, slot.x - 2, slot.y - 2);
		}
	}

	/** Petit cadenas de 5 × 6 pixels (avec son contour), placé en haut à gauche de la case. */
	private static void cadenas(GuiGraphicsExtractor g, int x, int y) {
		int anse = 0xFFD8DCE3;
		int corps = 0xFFF2C94C;
		int ombre = 0xFF3A2E10;
		g.fill(x + 1, y, x + 4, y + 1, anse);
		g.fill(x + 1, y + 1, x + 2, y + 2, anse);
		g.fill(x + 3, y + 1, x + 4, y + 2, anse);
		g.fill(x, y + 2, x + 5, y + 6, ombre);
		g.fill(x + 1, y + 3, x + 4, y + 5, corps);
		g.fill(x + 2, y + 4, x + 3, y + 5, ombre);
	}
}
