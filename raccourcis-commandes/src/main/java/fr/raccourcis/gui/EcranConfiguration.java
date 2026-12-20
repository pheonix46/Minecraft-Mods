package fr.raccourcis.gui;

import fr.raccourcis.Langue;
import fr.raccourcis.Raccourci;
import fr.raccourcis.RaccourcisConfig;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Onglet « Raccourcis » : ajouter, modifier, réordonner, masquer et supprimer les raccourcis.
 * Enregistré en quittant l'onglet (Terminé, Échap ou autre onglet) ; « Annuler » oublie les changements.
 */
public class EcranConfiguration extends EcranModerne {
	private static final int HAUT_LISTE = HAUT + 16;
	private static final int HAUTEUR_LIGNE = 24;
	// Minecraft 26.x utilise les codes de touches SDL : Tab = 9 (ce n'était 258 qu'avec GLFW).
	private static final int TOUCHE_TAB = 9;

	private static List<String> identifiantsObjets;

	private final List<Raccourci> travail = new ArrayList<>();
	private final Map<EditBox, String> completions = new HashMap<>();
	private final List<int[]> emplacementsIcones = new ArrayList<>();
	private final List<Raccourci> raccourcisIcones = new ArrayList<>();

	private int defilement;
	private int x0;
	private int largeur;
	private int colNom;
	private int largNom;
	private int colCommande;
	private int largCommande;
	private int colIcone;
	private int colId;
	private int colIdLargeur;

	public EcranConfiguration(Screen parent) {
		super(Onglet.RACCOURCIS, parent);
		for (Raccourci r : RaccourcisConfig.liste()) {
			travail.add(r.copie());
		}
	}

	private int lignesVisibles() {
		return Math.max(1, (this.height - HAUT_LISTE - 50) / HAUTEUR_LIGNE);
	}

	private void bornerDefilement() {
		int max = Math.max(0, travail.size() - lignesVisibles());
		defilement = Math.max(0, Math.min(defilement, max));
	}

	private BoutonModerne bouton(String texte, int x, int y, int w, String aide, Runnable action) {
		BoutonModerne b = new BoutonModerne(x, y, w, 20, Component.literal(texte), null, btn -> action.run());
		if (aide != null) {
			b.setTooltip(Tooltip.create(Component.literal(aide)));
		}
		return addRenderableWidget(b);
	}

	@Override
	protected void initContenu() {
		completions.clear();
		emplacementsIcones.clear();
		raccourcisIcones.clear();

		largeur = Math.min(this.width - 20, 600);
		x0 = (this.width - largeur) / 2;
		int disponible = largeur - 50 - 6 - 6 - 4 - 16 - 4 - 6 - 20;
		largNom = disponible * 28 / 100;
		largCommande = disponible * 38 / 100;
		int largId = disponible - largNom - largCommande;
		colIdLargeur = largId;
		colNom = x0 + 50 + 6;
		colCommande = colNom + largNom + 6;
		colIcone = colCommande + largCommande + 4;
		colId = colIcone + 16 + 4;
		int colSupprimer = colId + largId + 6;

		bornerDefilement();
		int visibles = lignesVisibles();
		for (int ligne = 0; ligne < visibles; ligne++) {
			int index = defilement + ligne;
			if (index >= travail.size()) {
				break;
			}
			Raccourci r = travail.get(index);
			int y = HAUT_LISTE + ligne * HAUTEUR_LIGNE;

			bouton("↑", x0, y, 16, Langue.t("Monter", "Move up"), () -> deplacer(index, -1)).active = index > 0;
			bouton("↓", x0 + 17, y, 16, Langue.t("Descendre", "Move down"), () -> deplacer(index, 1)).active = index < travail.size() - 1;
			BoutonModerne actif = bouton(r.actif ? "✔" : "✘", x0 + 34, y, 16,
					r.actif ? Langue.t("Affiché dans l'inventaire (cliquer pour masquer)", "Shown in the inventory (click to hide)") : Langue.t("Masqué (cliquer pour afficher)", "Hidden (click to show)"), () -> {
						r.actif = !r.actif;
						rebuildWidgets();
					});
			actif.setAlerte(!r.actif);

			ChampModerne nom = new ChampModerne(colNom, y, largNom, 20, Component.literal(Langue.t("Nom", "Name")));
			nom.setMaxLength(64);
			nom.setValue(r.nom);
			nom.moveCursorToStart(false);
			nom.setResponder(valeur -> r.nom = valeur);
			addRenderableWidget(nom);

			ChampModerne commande = new ChampModerne(colCommande, y, largCommande, 20, Component.literal(Langue.t("Commande", "Command")));
			commande.setMaxLength(256);
			commande.setValue(r.commande);
			commande.moveCursorToStart(false);
			commande.setHint(Component.literal(Langue.t("/commande, message ou https://…", "/command, message or https://…")));
			commande.setResponder(valeur -> r.commande = valeur);
			addRenderableWidget(commande);

			emplacementsIcones.add(new int[]{colIcone, y + 2});
			raccourcisIcones.add(r);

			ChampModerne id = new ChampIcone(colId, y, largId);
			id.setMaxLength(128);
			id.setValue(r.icone);
			id.moveCursorToStart(false);
			id.setHint(Component.literal("minecraft:anvil"));
			id.setResponder(valeur -> {
				r.icone = valeur;
				proposer(id, valeur);
			});
			addRenderableWidget(id);

			bouton("✕", colSupprimer, y, 20, Langue.t("Supprimer", "Delete"), () -> {
				travail.remove(index);
				rebuildWidgets();
			});
		}

		// Rangée du bas : la largeur des boutons s'adapte à la fenêtre pour que rien ne se chevauche.
		int yBas = this.height - 30;
		int largBouton = Math.max(40, Math.min(90, (largeur - 2 * 20 - 5 * 4) / 4));
		bouton(Langue.t("+ Ajouter", "+ Add"), x0, yBas, largBouton, null, () -> {
			travail.add(new Raccourci(Langue.t("Nouvelle commande", "New command"), "/", "minecraft:paper", true));
			defilement = travail.size();
			rebuildWidgets();
		}).active = travail.size() < RaccourcisConfig.MAXIMUM;
		bouton(Langue.t("Réinitialiser", "Reset"), x0 + largBouton + 4, yBas, largBouton,
				Langue.t("Revenir à la liste de départ (enregistré en quittant l'onglet)", "Back to the default list (saved when leaving the tab)"), () -> {
					travail.clear();
					travail.addAll(RaccourcisConfig.parDefaut());
					defilement = 0;
					rebuildWidgets();
				});

		int xPages = x0 + 2 * largBouton + 8;
		bouton("↑", xPages, yBas, 20, Langue.t("Page précédente", "Previous page"), () -> {
			defilement -= lignesVisibles();
			rebuildWidgets();
		}).active = defilement > 0;
		bouton("↓", xPages + 22, yBas, 20, Langue.t("Page suivante", "Next page"), () -> {
			defilement += lignesVisibles();
			rebuildWidgets();
		}).active = defilement + lignesVisibles() < travail.size();

		bouton(Langue.t("Annuler", "Cancel"), x0 + largeur - 2 * largBouton - 4, yBas, largBouton, Langue.t("Oublier les changements de cet onglet", "Discard the changes in this tab"),
				this::quitterSansEnregistrer);
		boutonTermine(x0 + largeur - largBouton, yBas, largBouton);
	}

	@Override
	protected void enregistrer() {
		travail.removeIf(r -> r.nom.isBlank() && r.commande.isBlank());
		RaccourcisConfig.remplacer(travail);
	}

	private void deplacer(int index, int sens) {
		int cible = index + sens;
		if (cible < 0 || cible >= travail.size()) {
			return;
		}
		Raccourci r = travail.remove(index);
		travail.add(cible, r);
		rebuildWidgets();
	}

	/** Affiche en gris la suite d'un identifiant d'objet ; Tab la complète. */
	private void proposer(EditBox champ, String saisie) {
		String texte = saisie.trim().toLowerCase(Locale.ROOT);
		completions.remove(champ);
		champ.setSuggestion(null);
		if (texte.isEmpty()) {
			return;
		}
		String recherche = texte.contains(":") ? texte : "minecraft:" + texte;
		for (String id : identifiants()) {
			if (id.startsWith(recherche) && !id.equals(recherche)) {
				String complet = texte.contains(":") ? id : id.substring("minecraft:".length());
				completions.put(champ, complet);
				champ.setSuggestion(complet.substring(texte.length()));
				return;
			}
		}
	}

	private static List<String> identifiants() {
		if (identifiantsObjets == null) {
			List<String> liste = new ArrayList<>();
			for (Identifier id : BuiltInRegistries.ITEM.keySet()) {
				liste.add(id.toString());
			}
			liste.sort(null);
			identifiantsObjets = liste;
		}
		return identifiantsObjets;
	}

	private static boolean estTab(KeyEvent event) {
		return event.shortcutKey() == TOUCHE_TAB || event.key() == TOUCHE_TAB;
	}

	/** Applique la complétion proposée ; renvoie vrai si quelque chose a été complété. */
	private boolean completer(EditBox champ) {
		String complet = completions.get(champ);
		if (complet == null) {
			return false;
		}
		champ.setValue(complet);
		champ.moveCursorToEnd(false);
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		GuiEventListener focus = getFocused();
		if (estTab(event) && focus instanceof EditBox champ && completer(champ)) {
			return true;
		}
		return super.keyPressed(event);
	}

	/** Champ d'identifiant d'objet : Tab y complète l'identifiant proposé en gris. */
	private class ChampIcone extends ChampModerne {
		ChampIcone(int x, int y, int largeur) {
			super(x, y, largeur, 20, Component.literal(Langue.t("Icône", "Icon")));
		}

		@Override
		public boolean keyPressed(KeyEvent event) {
			if (estTab(event) && completer(this)) {
				return true;
			}
			return super.keyPressed(event);
		}
	}

	@Override
	public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
		if (vertical != 0 && travail.size() > lignesVisibles()) {
			defilement += vertical > 0 ? -1 : 1;
			rebuildWidgets();
			return true;
		}
		return super.mouseScrolled(x, y, horizontal, vertical);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
		super.extractBackground(g, mouseX, mouseY, partialTick);
		int lignes = Math.max(1, Math.min(lignesVisibles(), travail.size() - defilement));
		panneau(g, x0 - 6, HAUT_LISTE - 16, largeur + 12, lignes * HAUTEUR_LIGNE + 20);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		super.extractRenderState(graphics, mouseX, mouseY, partialTick);
		entete(graphics, Langue.t("Nom", "Name"), colNom, largNom);
		entete(graphics, Langue.t("Commande (/...), message ou adresse web", "Command (/...), message or web address"), colCommande, largCommande + 20);
		entete(graphics, Langue.t("Icône (objet du jeu)", "Icon (game item)"), colId, colIdLargeur);
		for (int i = 0; i < emplacementsIcones.size(); i++) {
			int[] pos = emplacementsIcones.get(i);
			graphics.item(raccourcisIcones.get(i).pileIcone(), pos[0], pos[1]);
		}
		if (travail.isEmpty()) {
			graphics.centeredText(this.font, Langue.t("Aucune commande : cliquez sur « + Ajouter ».", "No commands: click \"+ Add\"."), this.width / 2, HAUT_LISTE + 6, GRIS);
		}
		String compte = travail.size() + "/" + RaccourcisConfig.MAXIMUM + Langue.t(" commandes", " commands");
		String bas = compte + Langue.t(" · Tab complète l'icône · sans « / », le texte part dans le chat · https://… ouvre la page", " · Tab completes the icon · without \"/\", the text goes to chat · https://… opens the page");
		if (this.font.width(bas) > this.width - 8) {
			bas = compte + Langue.t(" · Tab complète l'icône", " · Tab completes the icon");
		}
		graphics.centeredText(this.font, bas, this.width / 2, this.height - 9, GRIS);
	}

	/** Titre de colonne, raccourci avec « … » s'il ne tient pas dans sa colonne. */
	private void entete(GuiGraphicsExtractor graphics, String texte, int x, int largeurMax) {
		String affiche = texte;
		if (this.font.width(affiche) > largeurMax) {
			while (affiche.length() > 1 && this.font.width(affiche + "…") > largeurMax) {
				affiche = affiche.substring(0, affiche.length() - 1);
			}
			affiche = affiche + "…";
		}
		graphics.text(this.font, affiche, x, HAUT_LISTE - 11, GRIS);
	}
}
