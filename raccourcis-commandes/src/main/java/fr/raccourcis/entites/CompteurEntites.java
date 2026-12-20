package fr.raccourcis.entites;

import fr.raccourcis.Langue;
import com.mojang.blaze3d.platform.InputConstants;
import fr.raccourcis.entites.EntitesConfig.Regle;
import fr.raccourcis.scoreboard.ScoreboardModerne.Cadre;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Compte les entités autour du joueur (côté client, d'après ce que le serveur envoie)
 * et les affiche dans un petit panneau, du même style que la barre de raccourcis.
 */
public final class CompteurEntites {
	private static final int ACCENT = 0xFF6CB6FF;
	private static final int FOND = 0xC00E1016;
	private static final int BORD = 0xFF2C313C;
	private static final int TEXTE = 0xFFD8DEE9;
	private static final int GRIS = 0xFF7D8590;
	private static final int HAUTEUR_LIGNE = 10;
	private static final int MARGE = 5;
	private static final int LARGEUR_NOM_MAX = 130;
	private static final int TICKS_ENTRE_COMPTAGES = 10;
	private static final int BORD_ECRAN = 4;

	/** Une ligne du panneau : une sorte d'entité et son nombre. */
	public record Ligne(EntityType<?> type, String id, String nom, int nombre, Regle regle) {
	}

	private static final Map<EntityType<?>, ItemStack> ICONES = new HashMap<>();
	private static Map<EntityType<?>, Integer> comptes = Map.of();
	private static int ticks;
	private static KeyMapping touche;

	private CompteurEntites() {
	}

	private static KeyMapping.Category categorie;

	/** Catégorie « Raccourcis de commandes » dans Options → Commandes, partagée par les touches du mod. */
	public static KeyMapping.Category categorie() {
		if (categorie == null) {
			categorie = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("raccourcis", "raccourcis"));
		}
		return categorie;
	}

	public static void enregistrer() {
		KeyMapping.Category categorie = categorie();
		touche = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.raccourcis.compteur",
				InputConstants.Type.KEYBOARD, InputConstants.KEY_J, categorie));
		ClientTickEvents.END_CLIENT_TICK.register(CompteurEntites::tick);
		HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT,
				Identifier.fromNamespaceAndPath("raccourcis", "compteur_entites"), CompteurEntites::dessiner);
	}

	private static void tick(Minecraft minecraft) {
		while (touche.consumeClick()) {
			EntitesConfig.basculerAffichage();
			if (minecraft.player != null) {
				minecraft.player.sendOverlayMessage(Component.literal(EntitesConfig.affiche()
						? Langue.t(Langue.t("Compteur d'entités affiché", "Entity counter shown"), "Entity counter shown") : Langue.t(Langue.t("Compteur d'entités masqué", "Entity counter hidden"), "Entity counter hidden")));
			}
			ticks = TICKS_ENTRE_COMPTAGES;
		}
		if (minecraft.level == null || minecraft.player == null) {
			comptes = Map.of();
			return;
		}
		boolean utile = EntitesConfig.affiche() || minecraft.gui.screen() instanceof EcranEntites
				|| minecraft.gui.screen() instanceof EcranPlacementEntites;
		if (!utile || ++ticks < TICKS_ENTRE_COMPTAGES) {
			return;
		}
		ticks = 0;
		recompter(minecraft);
	}

	/** Compte maintenant (appelé aussi quand un réglage change, pour un affichage immédiat). */
	public static void recompter(Minecraft minecraft) {
		if (minecraft.level == null || minecraft.player == null) {
			return;
		}
		Map<EntityType<?>, Integer> nouveaux = new HashMap<>();
		int portee = EntitesConfig.portee();
		double portee2 = (double) portee * portee;
		boolean tout = EntitesConfig.tout();
		for (Entity entite : minecraft.level.entitiesForRendering()) {
			if (entite == minecraft.player) {
				continue;
			}
			if (!tout && (!(entite instanceof LivingEntity) || entite.getType() == EntityTypes.ARMOR_STAND)) {
				continue;
			}
			if (portee > 0 && entite.distanceToSqr(minecraft.player) > portee2) {
				continue;
			}
			nouveaux.merge(entite.getType(), 1, Integer::sum);
		}
		comptes = nouveaux;
	}

	public static int nombre(EntityType<?> type) {
		return comptes.getOrDefault(type, 0);
	}

	/** Les lignes du panneau : épinglées d'abord, puis les plus nombreuses ; les entités « Jamais » sont exclues. */
	public static List<Ligne> lignes() {
		List<Ligne> lignes = new ArrayList<>();
		for (Map.Entry<EntityType<?>, Integer> e : comptes.entrySet()) {
			String id = EntityType.getKey(e.getKey()).toString();
			Regle regle = EntitesConfig.regle(id);
			if (regle != Regle.JAMAIS) {
				lignes.add(new Ligne(e.getKey(), id, nom(e.getKey()), e.getValue(), regle));
			}
		}
		for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
			String id = EntityType.getKey(type).toString();
			if (!comptes.containsKey(type) && EntitesConfig.regle(id) == Regle.TOUJOURS) {
				lignes.add(new Ligne(type, id, nom(type), 0, Regle.TOUJOURS));
			}
		}
		lignes.sort(Comparator.comparing((Ligne l) -> l.regle() != Regle.TOUJOURS)
				.thenComparing(Ligne::nombre, Comparator.reverseOrder())
				.thenComparing(Ligne::nom));
		return lignes;
	}

	public static String nom(EntityType<?> type) {
		return type.getDescription().getString();
	}

	/** Icône : l'œuf d'apparition, sinon l'objet du même nom (chariot, bateau…), sinon rien. */
	public static ItemStack icone(EntityType<?> type) {
		return ICONES.computeIfAbsent(type, t -> {
			if (t == EntityTypes.PLAYER) {
				return new ItemStack(Items.PLAYER_HEAD);
			}
			if (t == EntityTypes.ITEM) {
				return new ItemStack(Items.CHEST);
			}
			if (t == EntityTypes.EXPERIENCE_ORB) {
				return new ItemStack(Items.EXPERIENCE_BOTTLE);
			}
			return SpawnEggItem.byId(t).map(h -> new ItemStack(h.value()))
					.or(() -> BuiltInRegistries.ITEM.getOptional(EntityType.getKey(t)).map(ItemStack::new))
					.orElse(ItemStack.EMPTY);
		});
	}

	/** Couleur selon la famille : rouge = hostile, vert = animal, bleu = aquatique… */
	public static int couleur(EntityType<?> type) {
		if (type == EntityTypes.PLAYER) {
			return 0xFFF2C94C;
		}
		MobCategory categorie = type.getCategory();
		if (categorie == MobCategory.MONSTER) {
			return 0xFFE0564F;
		}
		if (categorie == MobCategory.CREATURE) {
			return 0xFF7BD88F;
		}
		if (categorie == MobCategory.AMBIENT) {
			return 0xFFB39DDB;
		}
		if (categorie == MobCategory.WATER_CREATURE || categorie == MobCategory.WATER_AMBIENT
				|| categorie == MobCategory.UNDERGROUND_WATER_CREATURE || categorie == MobCategory.AXOLOTLS) {
			return 0xFF5FB4FF;
		}
		return 0xFF9AA0AA;
	}

	/** Petite icône (8 × 8) : l'objet à demi-taille, ou une pastille de couleur. */
	public static void dessinerIcone(GuiGraphicsExtractor g, EntityType<?> type, int x, int y) {
		ItemStack pile = icone(type);
		if (pile.isEmpty()) {
			g.fill(x + 2, y + 2, x + 6, y + 6, couleur(type));
			return;
		}
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().scale(0.5f, 0.5f);
		g.item(pile, 0, 0);
		g.pose().popMatrix();
	}

	/** Contenu prêt à dessiner, avec sa taille sans mise à l'échelle. */
	public record Panneau(int largeur, int hauteur, String total, List<Ligne> visibles, List<String> noms,
			String reste, String vide) {
	}

	private static void dessiner(GuiGraphicsExtractor g, DeltaTracker temps) {
		Minecraft minecraft = Minecraft.getInstance();
		if (!EntitesConfig.affiche() || minecraft.player == null || minecraft.level == null) {
			return;
		}
		// L'écran de placement dessine lui-même le panneau (qu'on y fait glisser).
		if (minecraft.gui.screen() instanceof EcranPlacementEntites) {
			return;
		}
		Panneau p = panneau();
		dessinerPanneau(g, p, cadre(g.guiWidth(), g.guiHeight(), p), false);
	}

	public static Panneau panneau() {
		Font police = Minecraft.getInstance().font;
		List<Ligne> toutes = lignes();
		int max = EntitesConfig.lignesMax();
		List<Ligne> visibles = max > 0 && toutes.size() > max ? toutes.subList(0, max) : toutes;
		int cachees = toutes.size() - visibles.size();
		int total = 0;
		for (Ligne l : toutes) {
			total += l.nombre();
		}
		String totalTexte = String.valueOf(total);
		int largeur = police.width(Langue.t("Entités", "Entities")) + 12 + police.width(totalTexte);
		List<String> noms = new ArrayList<>();
		for (Ligne l : visibles) {
			String nom = couper(police, l.nom(), LARGEUR_NOM_MAX);
			noms.add(nom);
			largeur = Math.max(largeur, 11 + police.width(nom) + 10 + police.width(String.valueOf(l.nombre())));
		}
		String reste = cachees > 0 ? Langue.t(Langue.t("+ ", "+ "), Langue.t("+ ", "+ ")) + cachees + Langue.t(Langue.t(" autre", " other"), " other") + (cachees > 1 ? "s" : "") : null;
		String vide = toutes.isEmpty() ? (EntitesConfig.portee() == 0 ? Langue.t(Langue.t("Aucune entité", "No entities"), "No entities") : Langue.t(Langue.t("Aucune entité à ", "No entities within "), "No entities within ") + EntitesConfig.portee() + Langue.t(Langue.t(" blocs", " blocks"), " blocks")) : null;
		if (reste != null) {
			largeur = Math.max(largeur, police.width(reste));
		}
		if (vide != null) {
			largeur = Math.max(largeur, police.width(vide));
		}
		int nbLignes = visibles.size() + (reste != null ? 1 : 0) + (vide != null ? 1 : 0);
		int w = largeur + 2 * MARGE;
		int h = MARGE + 11 + 3 + nbLignes * HAUTEUR_LIGNE + MARGE - 1;
		return new Panneau(w, h, totalTexte, visibles, noms, reste, vide);
	}

	/** Où se trouve le panneau à l'écran avec la position et la taille enregistrées (4 px de marge aux bords). */
	public static Cadre cadre(int largeurEcran, int hauteurEcran, Panneau p) {
		float echelle = EntitesConfig.taille();
		int w = Math.round(p.largeur() * echelle);
		int h = Math.round(p.hauteur() * echelle);
		int x = BORD_ECRAN + Math.round(EntitesConfig.x() * Math.max(0, largeurEcran - w - 2 * BORD_ECRAN));
		int y = BORD_ECRAN + Math.round(EntitesConfig.y() * Math.max(0, hauteurEcran - h - 2 * BORD_ECRAN));
		return new Cadre(x, y, w, h);
	}

	public static void dessinerPanneau(GuiGraphicsExtractor g, Panneau p, Cadre cadre, boolean surligne) {
		Font police = Minecraft.getInstance().font;
		int w = p.largeur();
		int h = p.hauteur();
		g.pose().pushMatrix();
		g.pose().translate(cadre.x(), cadre.y());
		g.pose().scale(EntitesConfig.taille(), EntitesConfig.taille());
		// Panneau : fond translucide, coins arrondis, liseré bleu en haut.
		int bord = surligne ? ACCENT : BORD;
		g.fill(1, 1, w - 1, h - 1, FOND);
		g.fill(1, 0, w - 1, 1, bord);
		g.fill(1, h - 1, w - 1, h, bord);
		g.fill(0, 1, 1, h - 1, bord);
		g.fill(w - 1, 1, w, h - 1, bord);
		g.fill(3, 1, w - 3, 2, ACCENT);

		int ty = MARGE;
		g.text(police, Langue.t("Entités", "Entities"), MARGE, ty, ACCENT);
		g.text(police, p.total(), w - MARGE - police.width(p.total()), ty, 0xFFFFFFFF);
		ty += 11;
		g.fill(MARGE, ty, w - MARGE, ty + 1, 0x30FFFFFF);
		ty += 3;
		for (int i = 0; i < p.visibles().size(); i++) {
			Ligne l = p.visibles().get(i);
			dessinerIcone(g, l.type(), MARGE, ty);
			int couleurNom = l.regle() == Regle.TOUJOURS ? 0xFFF2E6A7 : TEXTE;
			g.text(police, p.noms().get(i), MARGE + 11, ty, couleurNom);
			String n = String.valueOf(l.nombre());
			g.text(police, n, w - MARGE - police.width(n), ty, l.nombre() == 0 ? GRIS : couleur(l.type()));
			ty += HAUTEUR_LIGNE;
		}
		if (p.reste() != null) {
			g.text(police, p.reste(), MARGE, ty, GRIS);
			ty += HAUTEUR_LIGNE;
		}
		if (p.vide() != null) {
			g.text(police, p.vide(), MARGE, ty, GRIS);
		}
		g.pose().popMatrix();
	}

	public static String couper(Font police, String texte, int largeurMax) {
		if (police.width(texte) <= largeurMax) {
			return texte;
		}
		String t = texte;
		while (t.length() > 1 && police.width(t + "…") > largeurMax) {
			t = t.substring(0, t.length() - 1);
		}
		return t + "…";
	}
}
