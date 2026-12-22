package fr.raccourcis.tri;

import fr.raccourcis.Langue;
import fr.raccourcis.RaccourcisClient;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.inventory.ShulkerBoxScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.BundleItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.EnderChestBlock;
import net.minecraft.world.level.block.ShulkerBoxBlock;

import java.util.ArrayList;
import java.util.List;

/**
 * Tri prudent : un clic normal toutes les quelques ticks, et arrêt immédiat dès que
 * le contenu ne correspond plus à ce qui était prévu (correction du serveur, objet
 * ajouté, écran fermé…).
 */
public final class Trieur {
	/** Au-delà, on refuse : un tri ne devrait jamais demander autant de clics. */
	private static final int CLICS_MAX = 400;
	/** Délai accepté entre le clic droit sur le bloc et l'ouverture du coffre. */
	private static final long DELAI_OUVERTURE_MS = 2000;

	private static long dernierBlocConteneur;
	private static boolean dernierBlocEnder;

	private static AbstractContainerMenu menu;
	private static List<Integer> casesMenu;
	private static List<PlanTri.Clic> clics;
	private static int prochain;
	private static int attente;

	private Trieur() {
	}

	public static void enregistrer() {
		// Retient quand on fait un clic droit sur un vrai coffre : c'est ce qui le distingue d'un menu de plugin.
		UseBlockCallback.EVENT.register((joueur, monde, main, impact) -> {
			if (monde.isClientSide()) {
				Block bloc = monde.getBlockState(impact.getBlockPos()).getBlock();
				if (bloc instanceof ChestBlock || bloc instanceof BarrelBlock
						|| bloc instanceof ShulkerBoxBlock || bloc instanceof EnderChestBlock) {
					dernierBlocConteneur = System.currentTimeMillis();
					dernierBlocEnder = bloc instanceof EnderChestBlock;
				}
			}
			return InteractionResult.PASS;
		});
		ClientTickEvents.END_CLIENT_TICK.register(Trieur::tick);
	}

	/** Vrai si cet écran est un conteneur que l'on accepte de trier. */
	public static boolean triable(Screen ecran) {
		if (ecran instanceof InventoryScreen) {
			return true;
		}
		if (ecran instanceof ContainerScreen || ecran instanceof ShulkerBoxScreen) {
			return System.currentTimeMillis() - dernierBlocConteneur <= DELAI_OUVERTURE_MS;
		}
		return false;
	}

	/** Vrai si cet écran vient d'être ouvert par un clic droit sur un coffre de l'Ender. */
	public static boolean coffreEnder(Screen ecran) {
		return ecran instanceof ContainerScreen && dernierBlocEnder
				&& System.currentTimeMillis() - dernierBlocConteneur <= DELAI_OUVERTURE_MS;
	}

	public static boolean enCours() {
		return clics != null;
	}

	/** Bouton « Trier » : lance le tri, ou l'arrête s'il est déjà en cours. */
	public static void basculer(Minecraft minecraft, Screen ecran) {
		if (enCours()) {
			arreter(minecraft, Langue.t("Tri annulé.", "Sorting cancelled."));
			return;
		}
		if (Depot.enCours() || Retrait.enCours()) {
			return;
		}
		LocalPlayer joueur = minecraft.player;
		if (joueur == null || minecraft.gameMode == null) {
			return;
		}
		if (joueur.isCreative() || joueur.isSpectator()) {
			message(minecraft, Langue.t("Tri indisponible en mode créatif ou spectateur.", "Sorting unavailable in creative or spectator mode."));
			return;
		}
		AbstractContainerMenu menuActuel = joueur.containerMenu;
		if (!menuActuel.getCarried().isEmpty()) {
			message(minecraft, Langue.t("Posez d'abord l'objet que vous tenez.", "Put down the item you are holding first."));
			return;
		}
		List<Integer> cases = casesATrier(ecran, menuActuel);
		if (cases.isEmpty()) {
			return;
		}
		List<ItemStack> contenu = new ArrayList<>();
		for (int index : cases) {
			ItemStack pile = menuActuel.getSlot(index).getItem();
			if (pile.getItem() instanceof BundleItem) {
				message(minecraft, Langue.t("Tri impossible : un sac (bundle) est dans la zone à trier.", "Can't sort: a bundle is in the area to sort."));
				return;
			}
			contenu.add(pile);
		}
		List<PlanTri.Clic> plan = PlanTri.calculer(contenu);
		if (plan.isEmpty()) {
			message(minecraft, Langue.t("Déjà trié.", "Already sorted."));
			return;
		}
		if (plan.size() > CLICS_MAX) {
			message(minecraft, Langue.t("Tri trop long (", "Sort too long (") + plan.size() + Langue.t(" clics), annulé par prudence.", " clicks), cancelled to be safe."));
			return;
		}
		menu = menuActuel;
		casesMenu = cases;
		clics = plan;
		prochain = 0;
		attente = 0;
		message(minecraft, Langue.t("Tri en cours… (", "Sorting… (") + plan.size() + Langue.t(" clics)", " clicks)"));
	}

	/**
	 * Cases concernées : dans l'inventaire, les 27 cases principales (pas la barre d'action,
	 * ni l'armure, ni les cases verrouillées) ; dans un coffre, uniquement les cases du coffre.
	 */
	private static List<Integer> casesATrier(Screen ecran, AbstractContainerMenu menuActuel) {
		List<Integer> cases = new ArrayList<>();
		boolean inventaire = ecran instanceof InventoryScreen;
		for (int i = 0; i < menuActuel.slots.size(); i++) {
			Slot slot = menuActuel.slots.get(i);
			boolean duJoueur = slot.container instanceof Inventory;
			if (inventaire) {
				int n = slot.getContainerSlot();
				if (duJoueur && n >= 9 && n < 36 && !TriConfig.verrouillee(n)) {
					cases.add(i);
				}
			} else if (!duJoueur) {
				cases.add(i);
			}
		}
		return cases;
	}

	private static void tick(Minecraft minecraft) {
		if (clics == null) {
			return;
		}
		LocalPlayer joueur = minecraft.player;
		if (joueur == null || minecraft.gameMode == null || joueur.containerMenu != menu) {
			arreter(minecraft, Langue.t("Tri arrêté : le coffre a été fermé.", "Sorting stopped: the chest was closed."));
			return;
		}
		if (attente > 0) {
			attente--;
			return;
		}
		if (prochain >= clics.size()) {
			terminer(minecraft);
			return;
		}
		PlanTri.Clic clic = clics.get(prochain);
		if (!conforme(clic)) {
			arreter(minecraft, Langue.t("Tri arrêté : le contenu a changé (rien n'est perdu).", "Sorting stopped: the contents changed (nothing is lost)."));
			return;
		}
		minecraft.gameMode.handleContainerInput(menu.containerId, casesMenu.get(clic.caseZone()), 0,
				ContainerInput.PICKUP, joueur);
		prochain++;
		attente = Math.max(1, TriConfig.ticksEntreClics()) - 1;
	}

	/** Le jeu est-il exactement dans l'état prévu par la simulation ? */
	private static boolean conforme(PlanTri.Clic clic) {
		if (!PlanTri.identique(menu.getCarried(), clic.curseurAvant())) {
			return false;
		}
		ItemStack[] attendu = clic.zoneAvant();
		for (int i = 0; i < attendu.length; i++) {
			if (!PlanTri.identique(menu.getSlot(casesMenu.get(i)).getItem(), attendu[i])) {
				return false;
			}
		}
		return true;
	}

	private static void terminer(Minecraft minecraft) {
		int total = clics.size();
		effacer();
		message(minecraft, Langue.t("Tri terminé (", "Sorting done (") + total + Langue.t(" clics).", " clicks)."));
	}

	private static void arreter(Minecraft minecraft, String raison) {
		LocalPlayer joueur = minecraft.player;
		AbstractContainerMenu menuArrete = menu;
		List<Integer> cases = casesMenu;
		effacer();
		// Ne jamais laisser un objet « en main » : on le repose dans la première case vide.
		if (joueur != null && minecraft.gameMode != null && menuArrete != null
				&& joueur.containerMenu == menuArrete && !menuArrete.getCarried().isEmpty()) {
			for (int index : cases) {
				if (menuArrete.getSlot(index).getItem().isEmpty()) {
					minecraft.gameMode.handleContainerInput(menuArrete.containerId, index, 0, ContainerInput.PICKUP, joueur);
					break;
				}
			}
			if (!menuArrete.getCarried().isEmpty()) {
				raison = raison + Langue.t(" Un objet est resté sur le curseur : posez-le.", " An item is still on the cursor: put it down.");
			}
		}
		message(minecraft, raison);
		RaccourcisClient.LOGGER.info(raison);
	}

	private static void effacer() {
		menu = null;
		casesMenu = null;
		clics = null;
		prochain = 0;
	}

	private static void message(Minecraft minecraft, String texte) {
		if (minecraft.player != null) {
			minecraft.player.sendOverlayMessage(Component.literal(texte));
		}
	}
}
