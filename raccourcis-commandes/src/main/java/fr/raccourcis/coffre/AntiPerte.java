package fr.raccourcis.coffre;

import fr.raccourcis.Langue;
import fr.raccourcis.tri.TriConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Anti-perte des cases verrouillées : leur objet ne peut pas être jeté (Q en jeu, Q sur la case, ou lâché
 * hors de la fenêtre), et, en option, ne part pas vers un coffre ou un menu du serveur. Rien n'est envoyé
 * au serveur : le clic est simplement annulé dans le jeu, comme si on n'avait pas appuyé.
 */
public final class AntiPerte {
	/** L'objet tenu à la souris vient d'une case verrouillée. */
	private static boolean tenuVerrouille;

	private AntiPerte() {
	}

	private static boolean verrouillee(Slot slot) {
		return slot != null && slot.container instanceof Inventory && slot.getContainerSlot() < 36
				&& TriConfig.verrouillee(slot.getContainerSlot());
	}

	private static void prevenir(String fr, String en) {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.player != null) {
			minecraft.player.sendOverlayMessage(Component.literal(Langue.t(fr, en)));
		}
	}

	/** Touche Q en jeu (sans écran ouvert) : true pour annuler le jet. */
	public static boolean bloquerJetEnMain(Inventory inventaire) {
		if (!TriConfig.antiJet() || inventaire.getSelectedItem().isEmpty()
				|| !TriConfig.verrouillee(inventaire.getSelectedSlot())) {
			return false;
		}
		prevenir("Objet verrouillé : il n'a pas été jeté (touche V dans l'inventaire pour le déverrouiller).",
				"Locked item: it was not dropped (V key in the inventory to unlock it).");
		return true;
	}

	/** Un clic dans un écran de conteneur : true pour l'annuler. */
	public static boolean bloquerClic(AbstractContainerScreen<?> ecran, Slot slot, int idCase, int bouton, ContainerInput action) {
		ItemStack tenu = ecran.getMenu().getCarried();
		if (TriConfig.antiJet()) {
			if (action == ContainerInput.THROW && verrouillee(slot) && slot.hasItem()) {
				prevenir("Objet verrouillé : il n'a pas été jeté.", "Locked item: it was not dropped.");
				return true;
			}
			// Clic hors de la fenêtre avec un objet venu d'une case verrouillée : il serait jeté au sol.
			if (idCase == -999 && tenuVerrouille && !tenu.isEmpty()
					&& (action == ContainerInput.PICKUP || action == ContainerInput.THROW)) {
				prevenir("Objet verrouillé : il n'a pas été jeté. Reposez-le dans une case.",
						"Locked item: it was not dropped. Put it back in a slot.");
				return true;
			}
		}
		if (TriConfig.bloquerTransfert() && !(ecran instanceof InventoryScreen)) {
			if (action == ContainerInput.QUICK_MOVE && verrouillee(slot) && slot.hasItem()) {
				prevenir("Case verrouillée : l'objet reste dans votre inventaire.", "Locked slot: the item stays in your inventory.");
				return true;
			}
			// Touches 1-9 sur une case du coffre : l'objet de la barre d'action partirait dans le coffre.
			if (action == ContainerInput.SWAP && bouton >= 0 && bouton < 9 && TriConfig.verrouillee(bouton)
					&& slot != null && !(slot.container instanceof Inventory)) {
				prevenir("Case verrouillée : l'objet reste dans votre inventaire.", "Locked slot: the item stays in your inventory.");
				return true;
			}
		}
		// Retenir d'où vient l'objet tenu à la souris après ce clic.
		if (action == ContainerInput.PICKUP && slot != null && slot.hasItem()
				&& (tenu.isEmpty() || !ItemStack.isSameItemSameComponents(tenu, slot.getItem()))) {
			tenuVerrouille = verrouillee(slot);
		} else if (tenu.isEmpty()) {
			tenuVerrouille = false;
		}
		return false;
	}
}
