package fr.raccourcis.entites;

import fr.raccourcis.Langue;
import fr.raccourcis.entites.EntitesConfig.Regle;
import fr.raccourcis.gui.BoutonModerne;
import fr.raccourcis.gui.ChampModerne;
import fr.raccourcis.gui.EcranModerne;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Réglages du compteur d'entités : six choix en un clic, puis une seule liste où chaque
 * entité est « Auto » (affichée si présente), « Toujours » (épinglée) ou « Jamais » (masquée).
 * Les changements s'appliquent tout de suite.
 */
public class EcranEntites extends EcranModerne {
	private static final int HAUTEUR_LIGNE = 20;
	private static final int LARG_SEGMENT = 60;
	private static final int OR = 0xFFF2C94C;
	private static final int ROUGE = 0xFFE0564F;

	private String recherche = "";
	private List<EntityType<?>> entrees = new ArrayList<>();
	private int defilement;
	private int x0;
	private int largeur;
	private int hautListe;
	private int basListe;
	private BoutonModerne remise;

	public EcranEntites(Screen parent) {
		super(Onglet.ENTITES, parent);
	}

	@Override
	protected void initContenu() {
		largeur = Math.min(this.width - 20, 440);
		x0 = (this.width - largeur) / 2;
		int col = (largeur - 8) / 3;

		option(0, 0, col, Langue.t("Affichage : ", "Display: ") + (EntitesConfig.affiche() ? Langue.t("Oui", "Yes") : Langue.t("Non", "No")),
				Langue.t("Afficher le compteur à l'écran (touche J par défaut, modifiable dans Contrôles).", "Show the counter on screen (J key by default, can be changed in Controls)."),
				EntitesConfig::basculerAffichage);
		BoutonModerne position = BoutonModerne.texte(Component.literal(Langue.t("Position : ", "Position: ") + EntitesConfig.nomPosition() + "…"), col,
				b -> this.minecraft.gui.setScreen(new EcranPlacementEntites(this)));
		position.setX(x0 + col + 4);
		position.setY(HAUT);
		position.setTooltip(Tooltip.create(Component.literal(Langue.t("Ouvrir l'écran de placement : faites glisser le compteur à la souris, molette pour la taille.", "Open the placement screen: drag the counter with the mouse, scroll wheel for size."))));
		addRenderableWidget(position);
		option(2, 0, col, Langue.t("Portée : ", "Range: ") + EntitesConfig.nomPortee(),
				Langue.t("Distance autour de vous. « Tout le chargé » = tout ce que le serveur vous envoie.", "Distance around you. \"All loaded\" = everything the server sends you."),
				EntitesConfig::porteeSuivante);
		option(0, 1, col, Langue.t("Compter : ", "Count: ") + (EntitesConfig.tout() ? Langue.t("Tout", "All") : Langue.t("Créatures", "Creatures")),
				Langue.t("Créatures : mobs, animaux et joueurs.\nTout : aussi objets au sol, chariots, flèches, cadres…", "Creatures: mobs, animals and players.\nAll: also dropped items, minecarts, arrows, frames…"),
				EntitesConfig::basculerTout);
		option(1, 1, col, Langue.t("Lignes : ", "Lines: ") + EntitesConfig.nomLignes(),
				Langue.t("Nombre maximum de lignes ; le reste est résumé en « + N autres ».", "Maximum number of lines; the rest is summed up as \"+ N others\"."), EntitesConfig::lignesSuivantes);
		option(2, 1, col, Langue.t("Taille : ", "Size: ") + EntitesConfig.nomTaille(),
				Langue.t("Taille du panneau à l'écran.", "Size of the panel on screen."), EntitesConfig::tailleSuivante);

		ChampModerne champ = new ChampModerne(x0, HAUT + 62, largeur, 18, Component.literal(Langue.t("Rechercher", "Search")));
		champ.setHint(Component.literal(Langue.t("Rechercher une entité…", "Search for an entity…")));
		champ.setValue(recherche);
		champ.setResponder(valeur -> {
			recherche = valeur;
			defilement = 0;
			trier();
		});
		addRenderableWidget(champ);

		hautListe = HAUT + 88;
		basListe = this.height - 32;

		remise = BoutonModerne.texte(Component.literal(Langue.t("Tout remettre sur Auto", "Reset all to Auto")), 0, b -> {
			EntitesConfig.effacerRegles();
			rebuildWidgets();
		});
		remise.setX(x0);
		remise.setY(this.height - 26);
		remise.active = EntitesConfig.nombreRegles() > 0;
		addRenderableWidget(remise);

		boutonTermine(x0 + largeur - 90, this.height - 26, 90);

		trier();
	}

	private void option(int colonne, int ligne, int largeurCol, String texte, String aide, Runnable action) {
		BoutonModerne bouton = BoutonModerne.texte(Component.literal(texte), largeurCol, b -> {
			action.run();
			CompteurEntites.recompter(this.minecraft);
			rebuildWidgets();
		});
		bouton.setX(x0 + colonne * (largeurCol + 4));
		bouton.setY(HAUT + ligne * 24);
		bouton.setTooltip(Tooltip.create(Component.literal(aide)));
		addRenderableWidget(bouton);
	}

	/** Ordre de la liste : présentes autour de vous, puis réglées, puis alphabétique. Figé tant qu'on ne cherche pas. */
	private void trier() {
		String cle = simplifier(recherche);
		List<EntityType<?>> liste = new ArrayList<>();
		for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
			if (cle.isEmpty() || simplifier(CompteurEntites.nom(type)).contains(cle)
					|| EntityType.getKey(type).getPath().contains(cle)) {
				liste.add(type);
			}
		}
		liste.sort(Comparator.comparing((EntityType<?> t) -> CompteurEntites.nombre(t) == 0)
				.thenComparing(t -> EntitesConfig.regle(id(t)) == Regle.AUTO)
				.thenComparing(t -> -CompteurEntites.nombre(t))
				.thenComparing(CompteurEntites::nom));
		entrees = liste;
		bornerDefilement();
	}

	private static String simplifier(String texte) {
		return Normalizer.normalize(texte.toLowerCase(Locale.ROOT), Normalizer.Form.NFD).replaceAll("\\p{M}", "").trim();
	}

	private static String id(EntityType<?> type) {
		return EntityType.getKey(type).toString();
	}

	private int lignesVisibles() {
		return Math.max(1, (basListe - hautListe) / HAUTEUR_LIGNE);
	}

	private void bornerDefilement() {
		defilement = Math.max(0, Math.min(defilement, entrees.size() - lignesVisibles()));
	}

	@Override
	public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
		if (vertical != 0 && y >= hautListe && y < basListe) {
			defilement += vertical > 0 ? -1 : 1;
			bornerDefilement();
			return true;
		}
		return super.mouseScrolled(x, y, horizontal, vertical);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClic) {
		if (event.button() == com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT && event.y() >= hautListe && event.y() < basListe) {
			int ligne = (int) ((event.y() - hautListe) / HAUTEUR_LIGNE);
			int index = defilement + ligne;
			if (index < entrees.size()) {
				int xSegments = x0 + largeur - 3 * LARG_SEGMENT - 4;
				if (event.x() >= xSegments && event.x() < xSegments + 3 * LARG_SEGMENT) {
					int segment = (int) ((event.x() - xSegments) / LARG_SEGMENT);
					EntitesConfig.definirRegle(id(entrees.get(index)), Regle.values()[segment]);
					playButtonClick();
					// L'ordre de la liste ne change pas sous la souris ; seul le bouton de remise à zéro se met à jour.
					remise.active = EntitesConfig.nombreRegles() > 0;
					return true;
				}
			}
		}
		return super.mouseClicked(event, doubleClic);
	}

	private void playButtonClick() {
		net.minecraft.client.gui.components.AbstractWidget.playButtonClickSound(this.minecraft.getSoundManager());
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
		super.extractRenderState(g, mouseX, mouseY, partialTick);
		// Panneau de la liste.
		panneau(g, x0 - 1, hautListe - 3, largeur + 2, basListe - hautListe + 6);
		g.enableScissor(x0, hautListe, x0 + largeur, basListe);
		int visibles = lignesVisibles();
		for (int i = 0; i < visibles + 1; i++) {
			int index = defilement + i;
			if (index >= entrees.size()) {
				break;
			}
			EntityType<?> type = entrees.get(index);
			int y = hautListe + i * HAUTEUR_LIGNE;
			boolean survolLigne = mouseX >= x0 && mouseX < x0 + largeur && mouseY >= y && mouseY < y + HAUTEUR_LIGNE
					&& mouseY < basListe;
			if (survolLigne) {
				g.fill(x0 + 1, y, x0 + largeur - 1, y + HAUTEUR_LIGNE, 0x18FFFFFF);
			}
			var pile = CompteurEntites.icone(type);
			if (pile.isEmpty()) {
				g.fill(x0 + 10, y + 8, x0 + 14, y + 12, CompteurEntites.couleur(type));
			} else {
				g.item(pile, x0 + 4, y + 2);
			}
			int n = CompteurEntites.nombre(type);
			int xSegments = x0 + largeur - 3 * LARG_SEGMENT - 4;
			String compte = n > 0 ? "× " + n : "";
			int largCompte = this.font.width(compte);
			String nom = CompteurEntites.couper(this.font, CompteurEntites.nom(type), xSegments - (x0 + 26) - largCompte - 10);
			g.text(this.font, nom, x0 + 26, y + 6, n > 0 ? 0xFFFFFFFF : 0xFFA0A6B0);
			if (n > 0) {
				g.text(this.font, compte, xSegments - 8 - largCompte, y + 6, CompteurEntites.couleur(type));
			}
			dessinerSegments(g, xSegments, y + 3, EntitesConfig.regle(id(type)), mouseX, mouseY);
		}
		g.disableScissor();
		if (entrees.isEmpty()) {
			g.centeredText(this.font, Langue.t("Aucune entité ne correspond.", "No matching entity."), this.width / 2, hautListe + 10, 0xFFA0A6B0);
		}

		String aide = Langue.t("Auto : affichée si présente · Toujours : épinglée en haut · Jamais : masquée", "Auto: shown if present · Always: pinned on top · Never: hidden");
		if (this.font.width(aide) <= largeur) {
			g.centeredText(this.font, aide, this.width / 2, HAUT + 50, 0xFF8A919C);
		}
	}

	/** Le sélecteur à trois cases « Auto | Toujours | Jamais ». */
	private void dessinerSegments(GuiGraphicsExtractor g, int x, int y, Regle actuelle, int mouseX, int mouseY) {
		int h = 14;
		g.fill(x, y, x + 3 * LARG_SEGMENT, y + h, 0xFF1C1F27);
		for (Regle r : Regle.values()) {
			int sx = x + r.ordinal() * LARG_SEGMENT;
			boolean choisie = r == actuelle;
			boolean survol = mouseX >= sx && mouseX < sx + LARG_SEGMENT && mouseY >= y && mouseY < y + h && mouseY < basListe;
			int couleur = r == Regle.AUTO ? ACCENT : r == Regle.TOUJOURS ? OR : ROUGE;
			if (choisie) {
				g.fill(sx + 1, y + 1, sx + LARG_SEGMENT - 1, y + h - 1, (couleur & 0x00FFFFFF) | 0x50000000);
				g.fill(sx + 1, y + h - 2, sx + LARG_SEGMENT - 1, y + h - 1, couleur);
			} else if (survol) {
				g.fill(sx + 1, y + 1, sx + LARG_SEGMENT - 1, y + h - 1, 0x20FFFFFF);
			}
			if (r.ordinal() > 0) {
				g.fill(sx, y + 2, sx + 1, y + h - 2, 0xFF3A404D);
			}
			g.centeredText(this.font, r.nom(), sx + LARG_SEGMENT / 2, y + 3, choisie ? 0xFFFFFFFF : 0xFF8A919C);
		}
		g.fill(x, y, x + 3 * LARG_SEGMENT, y + 1, 0xFF3A404D);
		g.fill(x, y + h - 1, x + 3 * LARG_SEGMENT, y + h, 0xFF3A404D);
		g.fill(x, y, x + 1, y + h, 0xFF3A404D);
		g.fill(x + 3 * LARG_SEGMENT - 1, y, x + 3 * LARG_SEGMENT, y + h, 0xFF3A404D);
	}
}
