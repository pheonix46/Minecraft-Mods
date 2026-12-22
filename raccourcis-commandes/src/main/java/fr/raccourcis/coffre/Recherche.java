package fr.raccourcis.coffre;

import com.mojang.blaze3d.platform.InputConstants;
import fr.raccourcis.Langue;
import fr.raccourcis.gui.ChampModerne;
import fr.raccourcis.mixin.AbstractContainerScreenAccessor;
import fr.raccourcis.shulker.Shulkers;
import fr.raccourcis.tri.TriConfig;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.text.Normalizer;
import java.util.Collections;
import java.util.Locale;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.function.IntSupplier;

/**
 * Champ « Rechercher » à côté d'un coffre : les objets qui correspondent sont encadrés, les autres
 * assombris. Les boîtes de Shulker qui contiennent l'objet cherché sont encadrées aussi.
 * Le texte est gardé d'un coffre à l'autre, pour chercher dans plusieurs coffres à la suite.
 */
public final class Recherche {
	private static final int ACCENT = 0xFF6CB6FF;
	private static String requete = "";
	/** Écrans qui ont le champ de recherche (oubliés tout seuls à leur fermeture). */
	private static final Set<AbstractContainerScreen<?>> ECRANS = Collections.newSetFromMap(new WeakHashMap<>());

	private Recherche() {
	}

	/** Ajoute le champ ; {@code decalageY} : place sous les boutons du mod. */
	public static void ajouter(AbstractContainerScreen<?> ecran, IntSupplier decalageY) {
		AbstractContainerScreenAccessor acces = (AbstractContainerScreenAccessor) ecran;
		ChampModerne champ = new ChampModerne(0, 0, 96, 18, Langue.c("Rechercher", "Search"));
		champ.setMaxLength(40);
		champ.setValue(requete);
		champ.setHint(Langue.c("Rechercher…", "Search…").copy().withStyle(ChatFormatting.DARK_GRAY));
		champ.setResponder(texte -> requete = texte);
		champ.setTooltip(Tooltip.create(Langue.c(
				"Encadre les objets qui correspondent, y compris dans les boîtes de Shulker. Nom français ou anglais.",
				"Highlights matching items, including inside shulker boxes. Item name or id.")));
		Screens.getWidgets(ecran).add(champ);
		Runnable placer = () -> {
			champ.setX(acces.raccourcis$getLeftPos() + acces.raccourcis$getImageWidth() + 2);
			champ.setY(acces.raccourcis$getTopPos() + decalageY.getAsInt());
		};
		placer.run();
		ScreenEvents.beforeExtract(ecran).register((s, g, x, y, delta) -> placer.run());
		ECRANS.add(ecran);

		// Tant qu'on écrit, les touches vont au champ (sinon « E » fermerait le coffre, « 1 » déplacerait un objet…).
		ScreenKeyboardEvents.allowKeyPress(ecran).register((s, evenement) -> {
			if (!champ.isFocused()) {
				return true;
			}
			int touche = evenement.key();
			if (touche == InputConstants.KEY_ESCAPE || touche == InputConstants.KEY_RETURN || touche == InputConstants.KEY_NUMPADENTER) {
				champ.setFocused(false);
				ecran.setFocused(null);
				return false;
			}
			champ.keyPressed(evenement);
			return false;
		});
		// Un clic ailleurs (sur une case, par exemple) rend la main au coffre.
		ScreenMouseEvents.allowMouseClick(ecran).register((s, clic) -> {
			if (champ.isFocused() && !champ.isMouseOver(clic.x(), clic.y())) {
				champ.setFocused(false);
				ecran.setFocused(null);
			}
			return true;
		});
	}

	/** Appelé pour chaque case, après l'objet et avant la quantité. */
	public static void surligner(AbstractContainerScreen<?> ecran, GuiGraphicsExtractor g, Slot slot) {
		if (!ECRANS.contains(ecran) || !slot.hasItem() || !slot.isActive()) {
			return;
		}
		String cherche = normaliser(requete.trim());
		if (cherche.isEmpty()) {
			return;
		}
		int x = slot.x;
		int y = slot.y;
		int style = TriConfig.styleRecherche();
		if (correspond(slot.getItem(), cherche)) {
			if (style == 0) {
				cadre(g, x, y, 1, ACCENT);
				return;
			}
			// Marqué : cadre jaune de 2 pixels et voile ; très visible : le tout pulse doucement.
			double pulse = style == 2 ? (Math.sin(System.currentTimeMillis() / 220.0) + 1) / 2 : 1;
			int alphaCadre = style == 2 ? 150 + (int) (105 * pulse) : 255;
			int alphaVoile = style == 2 ? 30 + (int) (70 * pulse) : 64;
			g.fill(x, y, x + 16, y + 16, (alphaVoile << 24) | 0xFFD23F);
			cadre(g, x, y, 2, (alphaCadre << 24) | 0xFFD23F);
		} else {
			g.fill(x, y, x + 16, y + 16, style == 0 ? 0xB0101218 : 0xD0101218);
		}
	}

	/** Un cadre de « epaisseur » pixels autour de la case (16 x 16). */
	private static void cadre(GuiGraphicsExtractor g, int x, int y, int epaisseur, int couleur) {
		int e = epaisseur;
		g.fill(x - e, y - e, x + 16 + e, y, couleur);
		g.fill(x - e, y + 16, x + 16 + e, y + 16 + e, couleur);
		g.fill(x - e, y, x, y + 16, couleur);
		g.fill(x + 16, y, x + 16 + e, y + 16, couleur);
	}

	private static boolean correspond(ItemStack pile, String cherche) {
		if (correspondDirect(pile, cherche)) {
			return true;
		}
		return Shulkers.contenu(pile).nonEmptyItemCopyStream().anyMatch(s -> correspondDirect(s, cherche));
	}

	private static boolean correspondDirect(ItemStack pile, String cherche) {
		return normaliser(pile.getHoverName().getString()).contains(cherche)
				|| normaliser(new ItemStack(pile.getItem()).getHoverName().getString()).contains(cherche)
				|| BuiltInRegistries.ITEM.getKey(pile.getItem()).getPath().replace('_', ' ').contains(cherche);
	}

	/** Minuscules, sans accents : « Bûche » se trouve en tapant « buche ». */
	private static String normaliser(String texte) {
		return Normalizer.normalize(texte, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT);
	}
}
