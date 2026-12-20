package fr.pheonix46.raccourcis.gui;

import fr.pheonix46.raccourcis.Raccourci;
import fr.pheonix46.raccourcis.RaccourcisConfig;
import fr.pheonix46.raccourcis.tri.TriConfig;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.ChatFormatting;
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
 * Écran « Commandes de l'inventaire » : ajouter, modifier, réordonner, désactiver
 * et supprimer les raccourcis, en jeu. Rien n'est enregistré avant « Terminé ».
 */
public class EcranConfiguration extends Screen {
	private static final int HAUT_LISTE = 40;
	private static final int HAUTEUR_LIGNE = 24;
	// Minecraft 26.x utilise les codes de touches SDL : Tab = 9 (ce n'était 258 qu'avec GLFW).
	private static final int TOUCHE_TAB = 9;

	private static final int BLANC = 0xFFFFFFFF;
	private static final int GRIS = 0xFFA0A0A0;

	private static List<String> identifiantsObjets;

	private final Screen parent;
	private final List<Raccourci> travail = new ArrayList<>();
	private final Map<EditBox, String> completions = new HashMap<>();
	private final List<int[]> emplacementsIcones = new ArrayList<>();
	private final List<Raccourci> raccourcisIcones = new ArrayList<>();

	private int defilement;
	private int ticksTri = TriConfig.ticksEntreClics();
	private int xVitesse;
	private int largVitesse;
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
		super(Component.literal("Commandes de l'inventaire"));
		this.parent = parent;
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

	@Override
	protected void init() {
		completions.clear();
		emplacementsIcones.clear();
		raccourcisIcones.clear();

		largeur = Math.min(this.width - 20, 600);
		x0 = (this.width - largeur) / 2;
		int disponible = largeur - 46 - 6 - 6 - 4 - 16 - 4 - 6 - 20;
		largNom = disponible * 28 / 100;
		largCommande = disponible * 38 / 100;
		int largId = disponible - largNom - largCommande;
		colIdLargeur = largId;
		colNom = x0 + 46 + 6;
		colCommande = colNom + largNom + 6;
		colIcone = colCommande + largCommande + 4;
		colId = colIcone + 16 + 4;
		int colSupprimer = colId + largId + 6;

		// Vitesse du tri, en haut à gauche (en haut à droite, les notifications du jeu la cacheraient).
		largVitesse = Math.min(150, Math.max(100, largeur / 4));
		xVitesse = x0;
		Button vitesse = addRenderableWidget(Button.builder(libelleVitesse(), b -> {
					ticksTri = TriConfig.vitesseSuivante(ticksTri);
					b.setMessage(libelleVitesse());
					b.setTooltip(infoVitesse());
				})
				.bounds(xVitesse, 6, largVitesse, 20)
				.tooltip(infoVitesse())
				.build());

		bornerDefilement();
		int visibles = lignesVisibles();
		for (int ligne = 0; ligne < visibles; ligne++) {
			int index = defilement + ligne;
			if (index >= travail.size()) {
				break;
			}
			Raccourci r = travail.get(index);
			int y = HAUT_LISTE + ligne * HAUTEUR_LIGNE;

			Button monter = addRenderableWidget(Button.builder(Component.literal("↑"), b -> deplacer(index, -1))
					.bounds(x0, y, 14, 20).build());
			monter.active = index > 0;
			Button descendre = addRenderableWidget(Button.builder(Component.literal("↓"), b -> deplacer(index, 1))
					.bounds(x0 + 15, y, 14, 20).build());
			descendre.active = index < travail.size() - 1;
			addRenderableWidget(Button.builder(Component.literal(r.actif ? "✔" : "✘"), b -> {
						r.actif = !r.actif;
						rebuildWidgets();
					})
					.bounds(x0 + 30, y, 16, 20)
					.tooltip(Tooltip.create(Component.literal(r.actif ? "Affiché dans l'inventaire (cliquer pour masquer)" : "Masqué (cliquer pour afficher)")))
					.build());

			EditBox nom = new EditBox(this.font, colNom, y, largNom, 20, Component.literal("Nom"));
			nom.setMaxLength(64);
			nom.setValue(r.nom);
			nom.moveCursorToStart(false);
			nom.setResponder(valeur -> r.nom = valeur);
			addRenderableWidget(nom);

			EditBox commande = new EditBox(this.font, colCommande, y, largCommande, 20, Component.literal("Commande"));
			commande.setMaxLength(256);
			commande.setValue(r.commande);
			commande.moveCursorToStart(false);
			commande.setHint(Component.literal("/commande ou message"));
			commande.setResponder(valeur -> r.commande = valeur);
			addRenderableWidget(commande);

			emplacementsIcones.add(new int[]{colIcone, y + 2});
			raccourcisIcones.add(r);

			EditBox id = new ChampIcone(colId, y, largId);
			id.setMaxLength(128);
			id.setValue(r.icone);
			id.moveCursorToStart(false);
			id.setHint(Component.literal("minecraft:anvil"));
			id.setResponder(valeur -> {
				r.icone = valeur;
				proposer(id, valeur);
			});
			addRenderableWidget(id);

			addRenderableWidget(Button.builder(Component.literal("✕"), b -> {
						travail.remove(index);
						rebuildWidgets();
					})
					.bounds(colSupprimer, y, 20, 20)
					.tooltip(Tooltip.create(Component.literal("Supprimer")))
					.build());
		}

		// Rangée du bas : la largeur des boutons s'adapte à la fenêtre pour que rien ne se chevauche.
		int yBas = this.height - 34;
		int largBouton = Math.max(40, Math.min(90, (largeur - 2 * 20 - 5 * 4) / 4));
		Button ajouter = addRenderableWidget(Button.builder(Component.literal("Ajouter"), b -> {
			travail.add(new Raccourci("Nouvelle commande", "/", "minecraft:paper", true));
			defilement = travail.size();
			rebuildWidgets();
		}).bounds(x0, yBas, largBouton, 20).build());
		ajouter.active = travail.size() < RaccourcisConfig.MAXIMUM;

		addRenderableWidget(Button.builder(Component.literal("Réinitialiser"), b -> {
					travail.clear();
					travail.addAll(RaccourcisConfig.parDefaut());
					defilement = 0;
					rebuildWidgets();
				}).bounds(x0 + largBouton + 4, yBas, largBouton, 20)
				.tooltip(Tooltip.create(Component.literal("Revenir à la liste de départ (pas enregistré avant « Terminé »)")))
				.build());

		int xPages = x0 + 2 * largBouton + 8;
		Button pageHaut = addRenderableWidget(Button.builder(Component.literal("↑"), b -> {
			defilement -= lignesVisibles();
			rebuildWidgets();
		}).bounds(xPages, yBas, 20, 20).tooltip(Tooltip.create(Component.literal("Page précédente"))).build());
		pageHaut.active = defilement > 0;
		Button pageBas = addRenderableWidget(Button.builder(Component.literal("↓"), b -> {
			defilement += lignesVisibles();
			rebuildWidgets();
		}).bounds(xPages + 22, yBas, 20, 20).tooltip(Tooltip.create(Component.literal("Page suivante"))).build());
		pageBas.active = defilement + lignesVisibles() < travail.size();

		addRenderableWidget(Button.builder(Component.literal("Annuler"), b -> onClose())
				.bounds(x0 + largeur - 2 * largBouton - 4, yBas, largBouton, 20).build());
		addRenderableWidget(Button.builder(Component.literal("Terminé"), b -> {
			travail.removeIf(r -> r.nom.isBlank() && r.commande.isBlank());
			RaccourcisConfig.remplacer(travail);
			TriConfig.definirTicksEntreClics(ticksTri);
			this.minecraft.gui.setScreen(parent);
		}).bounds(x0 + largeur - largBouton, yBas, largBouton, 20).build());
	}

	private Component libelleVitesse() {
		return Component.literal("Tri : " + TriConfig.nomVitesse(ticksTri));
	}

	private Tooltip infoVitesse() {
		Component texte = Component.literal("Vitesse du tri : " + TriConfig.clicsParSeconde(ticksTri)
				+ " clics par seconde (" + ticksTri + (ticksTri > 1 ? " ticks" : " tick") + " entre deux clics).\n")
				.append(ticksTri <= 1
						? Component.literal("Très rapide : risque d'être signalé par l'anticheat.").withStyle(ChatFormatting.RED)
						: Component.literal("Plus lent = plus sûr face à l'anticheat. Cliquer pour changer.").withStyle(ChatFormatting.GRAY));
		return Tooltip.create(texte);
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
	private class ChampIcone extends EditBox {
		ChampIcone(int x, int y, int largeur) {
			super(EcranConfiguration.this.font, x, y, largeur, 20, Component.literal("Icône"));
		}

		@Override
		public boolean keyPressed(KeyEvent event) {
			if (estTab(event)) {
				if (completer(this)) {
					return true;
				}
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
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		super.extractRenderState(graphics, mouseX, mouseY, partialTick);
		// Le titre se décale à droite du bouton de vitesse s'il le chevaucherait.
		int largTitre = this.font.width(this.title);
		if (this.width / 2 - largTitre / 2 - 6 < xVitesse + largVitesse) {
			graphics.text(this.font, this.title, xVitesse + largVitesse + 8, 12, BLANC);
		} else {
			graphics.centeredText(this.font, this.title, this.width / 2, 12, BLANC);
		}
		entete(graphics, "Nom", colNom, largNom);
		entete(graphics, "Commande (/...) ou message", colCommande, largCommande + 20);
		entete(graphics, "Icône (objet du jeu)", colId, colIdLargeur);
		for (int i = 0; i < emplacementsIcones.size(); i++) {
			int[] pos = emplacementsIcones.get(i);
			graphics.item(raccourcisIcones.get(i).pileIcone(), pos[0], pos[1]);
		}
		if (travail.isEmpty()) {
			graphics.centeredText(this.font, "Aucune commande : cliquez sur « Ajouter ».", this.width / 2, HAUT_LISTE + 10, GRIS);
		}
		String compte = travail.size() + "/" + RaccourcisConfig.MAXIMUM + " commandes";
		String bas = compte + " · Tab complète l'icône · sans « / », le texte part dans le chat";
		if (this.font.width(bas) > this.width - 8) {
			bas = compte + " · Tab complète l'icône";
		}
		graphics.centeredText(this.font, bas, this.width / 2, this.height - 11, GRIS);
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

	@Override
	public void onClose() {
		this.minecraft.gui.setScreen(parent);
	}
}
