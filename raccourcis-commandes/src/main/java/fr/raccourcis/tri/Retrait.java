package fr.raccourcis.tri;

import fr.raccourcis.Langue;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * « Retirer » : prend dans le coffre ouvert les piles dont l'objet est déjà dans l'inventaire (cases principales
 * et barre d'action), par un Maj+clic normal par pile, au rythme du tri. C'est l'inverse de {@link Depot}.
 * S'arrête proprement quand l'inventaire n'a plus de place.
 */
public final class Retrait {
	private record Envoi(int caseMenu, ItemStack attendu) {
	}

	private static AbstractContainerMenu menu;
	private static List<Envoi> envois;
	private static int prochain;
	private static int attente;
	private static int faits;

	private Retrait() {
	}

	public static void enregistrer() {
		ClientTickEvents.END_CLIENT_TICK.register(Retrait::tick);
	}

	public static boolean enCours() {
		return envois != null;
	}

	public static void lancer(Minecraft minecraft) {
		LocalPlayer joueur = minecraft.player;
		if (joueur == null || minecraft.gameMode == null || enCours() || Depot.enCours() || Trieur.enCours()) {
			return;
		}
		if (joueur.isCreative() || joueur.isSpectator()) {
			message(minecraft, Langue.t("Retrait indisponible en mode créatif ou spectateur.",
					"Withdrawal unavailable in creative or spectator mode."));
			return;
		}
		AbstractContainerMenu menuActuel = joueur.containerMenu;
		if (!menuActuel.getCarried().isEmpty()) {
			message(minecraft, Langue.t("Posez d'abord l'objet que vous tenez.", "Put down the item you are holding first."));
			return;
		}
		List<ItemStack> dansLInventaire = new ArrayList<>();
		for (Slot slot : menuActuel.slots) {
			if (slot.container instanceof Inventory && slot.getContainerSlot() < 36 && slot.hasItem()) {
				dansLInventaire.add(slot.getItem());
			}
		}
		List<Envoi> liste = new ArrayList<>();
		for (int i = 0; i < menuActuel.slots.size(); i++) {
			Slot slot = menuActuel.slots.get(i);
			if (!(slot.container instanceof Inventory) && slot.hasItem()
					&& dansLInventaire.stream().anyMatch(s -> ItemStack.isSameItemSameComponents(s, slot.getItem()))) {
				liste.add(new Envoi(i, slot.getItem().copy()));
			}
		}
		if (liste.isEmpty()) {
			message(minecraft, Langue.t("Rien à retirer : aucun objet de ce coffre n'est déjà dans votre inventaire.",
					"Nothing to withdraw: none of the items in this chest are already in your inventory."));
			return;
		}
		menu = menuActuel;
		envois = liste;
		prochain = 0;
		attente = 0;
		faits = 0;
	}

	/** Reste-t-il de la place dans l'inventaire (case vide, ou pile du même objet pas pleine) pour cet objet ? */
	private static boolean placePour(AbstractContainerMenu menuActuel, ItemStack objet) {
		for (Slot slot : menuActuel.slots) {
			if (!(slot.container instanceof Inventory) || slot.getContainerSlot() >= 36) {
				continue;
			}
			ItemStack present = slot.getItem();
			if (present.isEmpty()
					|| (ItemStack.isSameItemSameComponents(present, objet) && present.getCount() < present.getMaxStackSize())) {
				return true;
			}
		}
		return false;
	}

	private static void tick(Minecraft minecraft) {
		if (envois == null) {
			return;
		}
		LocalPlayer joueur = minecraft.player;
		if (joueur == null || minecraft.gameMode == null || joueur.containerMenu != menu) {
			finir(minecraft, Langue.t("Retrait arrêté : le coffre a été fermé.", "Withdrawal stopped: the chest was closed."));
			return;
		}
		if (attente > 0) {
			attente--;
			return;
		}
		// Les piles qui ont changé entre-temps (déjà déplacées…) sont simplement sautées.
		while (prochain < envois.size()) {
			Envoi envoi = envois.get(prochain++);
			if (menu.getCarried().isEmpty() && PlanTri.identique(menu.getSlot(envoi.caseMenu()).getItem(), envoi.attendu())) {
				if (!placePour(menu, envoi.attendu())) {
					finir(minecraft, Langue.t("Retrait arrêté : l'inventaire est plein (" + faits + (faits > 1 ? " piles retirées)." : " pile retirée)."),
							"Withdrawal stopped: your inventory is full (" + faits + (faits == 1 ? " stack taken)." : " stacks taken).")));
					return;
				}
				minecraft.gameMode.handleContainerInput(menu.containerId, envoi.caseMenu(), 0, ContainerInput.QUICK_MOVE, joueur);
				faits++;
				attente = Math.max(1, TriConfig.ticksEntreClics()) - 1;
				return;
			}
		}
		finir(minecraft, Langue.t("Retrait terminé (" + faits + (faits > 1 ? " piles)." : " pile)."),
				"Withdrawal done (" + faits + (faits > 1 ? " stacks)." : " stack).")));
	}

	private static void finir(Minecraft minecraft, String texte) {
		menu = null;
		envois = null;
		message(minecraft, texte);
	}

	private static void message(Minecraft minecraft, String texte) {
		if (minecraft.player != null) {
			minecraft.player.sendOverlayMessage(Component.literal(texte));
		}
	}
}
