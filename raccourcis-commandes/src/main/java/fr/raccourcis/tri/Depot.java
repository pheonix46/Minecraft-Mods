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
 * « Déposer » : envoie dans le coffre ouvert les objets de l'inventaire qu'il contient déjà, par un
 * Maj+clic normal par pile, au rythme du tri. La barre d'action et les cases verrouillées ne bougent pas.
 */
public final class Depot {
	private record Envoi(int caseMenu, ItemStack attendu) {
	}

	private static AbstractContainerMenu menu;
	private static List<Envoi> envois;
	private static int prochain;
	private static int attente;
	private static int faits;

	private Depot() {
	}

	public static void enregistrer() {
		ClientTickEvents.END_CLIENT_TICK.register(Depot::tick);
	}

	public static boolean enCours() {
		return envois != null;
	}

	public static void lancer(Minecraft minecraft) {
		LocalPlayer joueur = minecraft.player;
		if (joueur == null || minecraft.gameMode == null || enCours() || Retrait.enCours() || Trieur.enCours()) {
			return;
		}
		if (joueur.isCreative() || joueur.isSpectator()) {
			message(minecraft, Langue.t("Dépôt indisponible en mode créatif ou spectateur.",
					"Deposit unavailable in creative or spectator mode."));
			return;
		}
		AbstractContainerMenu menuActuel = joueur.containerMenu;
		if (!menuActuel.getCarried().isEmpty()) {
			message(minecraft, Langue.t("Posez d'abord l'objet que vous tenez.", "Put down the item you are holding first."));
			return;
		}
		List<ItemStack> dansLeCoffre = new ArrayList<>();
		for (Slot slot : menuActuel.slots) {
			if (!(slot.container instanceof Inventory) && slot.hasItem()) {
				dansLeCoffre.add(slot.getItem());
			}
		}
		List<Envoi> liste = new ArrayList<>();
		for (int i = 0; i < menuActuel.slots.size(); i++) {
			Slot slot = menuActuel.slots.get(i);
			int n = slot.getContainerSlot();
			if (slot.container instanceof Inventory && n >= 9 && n < 36 && slot.hasItem() && !TriConfig.verrouillee(n)
					&& dansLeCoffre.stream().anyMatch(s -> ItemStack.isSameItemSameComponents(s, slot.getItem()))) {
				liste.add(new Envoi(i, slot.getItem().copy()));
			}
		}
		if (liste.isEmpty()) {
			message(minecraft, Langue.t("Rien à déposer : aucun objet de l'inventaire n'est déjà dans ce coffre.",
					"Nothing to deposit: none of your items are already in this chest."));
			return;
		}
		menu = menuActuel;
		envois = liste;
		prochain = 0;
		attente = 0;
		faits = 0;
	}

	private static void tick(Minecraft minecraft) {
		if (envois == null) {
			return;
		}
		LocalPlayer joueur = minecraft.player;
		if (joueur == null || minecraft.gameMode == null || joueur.containerMenu != menu) {
			finir(minecraft, Langue.t("Dépôt arrêté : le coffre a été fermé.", "Deposit stopped: the chest was closed."));
			return;
		}
		if (attente > 0) {
			attente--;
			return;
		}
		// Les piles qui ont changé entre-temps (déjà déplacées, coffre plein…) sont simplement sautées.
		while (prochain < envois.size()) {
			Envoi envoi = envois.get(prochain++);
			if (menu.getCarried().isEmpty() && PlanTri.identique(menu.getSlot(envoi.caseMenu()).getItem(), envoi.attendu())) {
				minecraft.gameMode.handleContainerInput(menu.containerId, envoi.caseMenu(), 0, ContainerInput.QUICK_MOVE, joueur);
				faits++;
				attente = Math.max(1, TriConfig.ticksEntreClics()) - 1;
				return;
			}
		}
		finir(minecraft, Langue.t("Dépôt terminé (" + faits + (faits > 1 ? " piles)." : " pile)."),
				"Deposit done (" + faits + (faits > 1 ? " stacks)." : " stack).")));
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
