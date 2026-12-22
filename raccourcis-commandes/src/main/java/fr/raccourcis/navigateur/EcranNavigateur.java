package fr.raccourcis.navigateur;

import fr.raccourcis.Langue;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.dimaskama.mcef.api.MCEFApi;
import net.dimaskama.mcef.api.MCEFBrowser;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Le navigateur : barre d'adresse, boutons Précédent / Suivant / Recharger, favori, puis la page.
 * La page est rendue par Chromium (MCEF Modern) à la vraie résolution de la fenêtre, pour un texte net.
 */
public final class EcranNavigateur extends Screen {
	private static final int MARGE = 4;
	private static final int HAUT_PAGE = 48;
	private static final int FOND = 0xF0101218;
	private static final int ACCENT = 0xFF6CB6FF;

	private MCEFBrowser navigateur;
	private String erreur;
	private EditBox adresse;
	private Button boutonFavori;
	private String derniereVue = "";
	/** Page à ouvrir à la place de la dernière consultée (lien du chat, par exemple). */
	private final String pageDemandee;

	public EcranNavigateur() {
		this(null);
	}

	public EcranNavigateur(String pageDemandee) {
		super(Component.literal(Langue.t("Navigateur", "Browser")));
		this.pageDemandee = pageDemandee;
		MCEFApi.initialize();
	}

	private String pageDeDepart() {
		return pageDemandee != null ? pageDemandee : NavigateurConfig.pageDeDepart();
	}

	// --- Zone de la page, en coordonnées d'écran (pixels GUI) ---

	private int pageX() {
		return MARGE;
	}

	private int pageY() {
		return HAUT_PAGE;
	}

	private int pageLargeur() {
		return Math.max(1, this.width - 2 * MARGE);
	}

	private int pageHauteur() {
		return Math.max(1, this.height - HAUT_PAGE - MARGE);
	}

	private boolean dansLaPage(double x, double y) {
		return x >= pageX() && x < pageX() + pageLargeur() && y >= pageY() && y < pageY() + pageHauteur();
	}

	private static double echelle() {
		return Minecraft.getInstance().getWindow().getGuiScale();
	}

	@Override
	protected void init() {
		int x = MARGE;
		addRenderableWidget(Button.builder(Component.literal("◀"), b -> {
			if (navigateur != null && navigateur.getCefBrowser().canGoBack()) {
				navigateur.getCefBrowser().goBack();
			}
		}).bounds(x, 4, 20, 20).tooltip(Tooltip.create(Component.literal(Langue.t("Page précédente", "Previous page")))).build());
		x += 22;
		addRenderableWidget(Button.builder(Component.literal("▶"), b -> {
			if (navigateur != null && navigateur.getCefBrowser().canGoForward()) {
				navigateur.getCefBrowser().goForward();
			}
		}).bounds(x, 4, 20, 20).tooltip(Tooltip.create(Component.literal(Langue.t("Page suivante", "Next page")))).build());
		x += 22;
		addRenderableWidget(Button.builder(Component.literal("⟳"), b -> {
			if (navigateur != null) {
				navigateur.getCefBrowser().reload();
			}
		}).bounds(x, 4, 20, 20).tooltip(Tooltip.create(Component.literal(Langue.t("Recharger", "Reload")))).build());
		x += 24;

		int largeurAdresse = Math.max(60, this.width - x - MARGE - 68);
		String valeur = adresse != null ? adresse.getValue() : derniereVue.isEmpty() ? pageDeDepart() : derniereVue;
		adresse = new EditBox(this.font, x, 4, largeurAdresse, 20, Component.literal(Langue.t("Adresse", "Address")));
		adresse.setMaxLength(2048);
		adresse.setValue(valeur);
		adresse.moveCursorToStart(false);
		adresse.setHint(Component.literal(Langue.t("Adresse ou recherche…", "Address or search…")));
		addRenderableWidget(adresse);

		int xz = adresse.getX() + adresse.getWidth() + 4;
		addRenderableWidget(Button.builder(Component.literal("−"), b -> changerZoom(-0.1))
				.bounds(xz, 4, 20, 20).tooltip(Tooltip.create(Component.literal(Langue.t("Dézoomer", "Zoom out")))).build());
		addRenderableWidget(Button.builder(Component.literal("+"), b -> changerZoom(0.1))
				.bounds(xz + 22, 4, 20, 20).tooltip(Tooltip.create(Component.literal(Langue.t("Zoomer", "Zoom in")))).build());

		boutonFavori = Button.builder(Component.literal("☆"), b -> {
			if (navigateur != null) {
				NavigateurConfig.basculerFavori(navigateur.getCefBrowser().getURL());
				rebuildWidgets();
			}
		}).bounds(this.width - MARGE - 20, 4, 20, 20).build();
		majBoutonFavori();
		addRenderableWidget(boutonFavori);

		// Les favoris, sur une ligne.
		int fx = MARGE;
		List<NavigateurConfig.Favori> favoris = NavigateurConfig.favoris();
		for (NavigateurConfig.Favori favori : favoris) {
			int largeur = Math.min(120, this.font.width(favori.nom) + 12);
			if (fx + largeur > this.width - MARGE) {
				break;
			}
			addRenderableWidget(Button.builder(Component.literal(favori.nom), b -> charger(favori.adresse))
					.bounds(fx, 27, largeur, 18).tooltip(Tooltip.create(Component.literal(favori.adresse))).build());
			fx += largeur + 2;
		}

		if (navigateur != null) {
			redimensionner();
		}
	}

	/** Zoom voulu : réglé à la main, sinon selon la taille de l'interface (texte lisible sur grand écran). */
	private static double zoomVoulu() {
		double manuel = NavigateurConfig.zoomManuel();
		return manuel > 0 ? manuel : Math.max(1.0, echelle() / 2.0);
	}

	private void changerZoom(double pas) {
		NavigateurConfig.definirZoom(zoomVoulu() + pas);
		appliquerZoom();
		if (this.minecraft.player != null) {
			this.minecraft.player.sendOverlayMessage(Component.literal(Langue.t("Zoom : ", "Zoom: ") + Math.round(zoomVoulu() * 100) + " %"));
		}
	}

	/** Chromium compte le zoom en niveaux : facteur = 1,2 ^ niveau. */
	private void appliquerZoom() {
		if (navigateur == null) {
			return;
		}
		double niveau = Math.log(zoomVoulu()) / Math.log(1.2);
		if (Math.abs(navigateur.getCefBrowser().getZoomLevel() - niveau) > 0.01) {
			navigateur.getCefBrowser().setZoomLevel(niveau);
		}
	}

	private void majBoutonFavori() {
		if (boutonFavori == null) {
			return;
		}
		boolean favori = navigateur != null && NavigateurConfig.estFavori(navigateur.getCefBrowser().getURL());
		boutonFavori.setMessage(Component.literal(favori ? "★" : "☆"));
		boutonFavori.setTooltip(Tooltip.create(Component.literal(favori ? Langue.t("Retirer des favoris", "Remove from favorites") : Langue.t("Ajouter aux favoris", "Add to favorites"))));
	}

	private void redimensionner() {
		double s = echelle();
		navigateur.resize((int) Math.round(pageLargeur() * s), (int) Math.round(pageHauteur() * s));
	}

	@Override
	public void tick() {
		if (navigateur == null && erreur == null) {
			CompletableFuture<MCEFApi> attente = MCEFApi.getInstanceFuture();
			if (attente.isDone()) {
				if (attente.isCompletedExceptionally()) {
					erreur = Langue.t("Chromium n'a pas pu démarrer (voir le journal du jeu).", "Chromium could not start (see the game log).");
				} else {
					navigateur = attente.join().createBrowser(pageDeDepart(), false);
					redimensionner();
					navigateur.setFocus(true);
					saisiePage(true);
				}
			}
		}
		if (navigateur != null) {
			appliquerZoom();
			String actuelle = navigateur.getCefBrowser().getURL();
			if (actuelle != null && !actuelle.isEmpty() && !actuelle.equals(derniereVue)) {
				derniereVue = actuelle;
				NavigateurConfig.retenir(actuelle);
				if (!adresse.isFocused()) {
					adresse.setValue(actuelle);
					adresse.moveCursorToStart(false);
				}
				majBoutonFavori();
			}
		}
	}

	/** Ouvre une adresse, ou lance une recherche si ce n'en est pas une. */
	private void charger(String texte) {
		String t = texte.trim();
		if (t.isEmpty() || navigateur == null) {
			return;
		}
		String url;
		if (t.contains("://")) {
			url = t;
		} else if (!t.contains(" ") && t.contains(".")) {
			url = "https://" + t;
		} else {
			url = "https://duckduckgo.com/?q=" + URLEncoder.encode(t, StandardCharsets.UTF_8);
		}
		navigateur.getCefBrowser().loadURL(url);
		adresse.setValue(url);
		adresse.moveCursorToStart(false);
		adresse.setFocused(false);
		setFocused(null);
		navigateur.setFocus(true);
		saisiePage(true);
	}

	/**
	 * Depuis Minecraft 26.3 le jeu n'envoie les caractères tapés que si un champ de texte l'a demandé (SDL).
	 * La page web n'est pas un champ du jeu : on le demande nous-mêmes quand elle a le focus.
	 */
	private void saisiePage(boolean actif) {
		Minecraft.getInstance().onTextInputFocusChange(this, actif);
	}

	// --- Dessin ---

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
		g.fill(0, 0, this.width, HAUT_PAGE - 2, FOND);
		g.fill(pageX() - 1, pageY() - 1, pageX() + pageLargeur() + 1, pageY() + pageHauteur() + 1, 0xFF2A2F38);
		GpuTextureView texture = navigateur == null ? null : navigateur.getTextureView();
		if (texture != null) {
			g.blit(texture, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR),
					pageX(), pageY(), pageX() + pageLargeur(), pageY() + pageHauteur(), 0f, 1f, 0f, 1f);
			if (dansLaPage(mouseX, mouseY)) {
				g.requestCursor(navigateur.getCursorType());
			}
		} else {
			g.fill(pageX(), pageY(), pageX() + pageLargeur(), pageY() + pageHauteur(), FOND);
			g.centeredText(this.font, Component.literal(etat()), this.width / 2, pageY() + pageHauteur() / 2 - 4,
					erreur != null ? 0xFFFF6B6B : 0xFFE6E8EB);
			if (erreur == null) {
				g.centeredText(this.font, Component.literal(Langue.t("La première fois, Chromium est téléchargé (une seule fois).", "The first time, Chromium is downloaded (only once).")),
						this.width / 2, pageY() + pageHauteur() / 2 + 10, 0xFF8A919C);
			}
		}
		super.extractRenderState(g, mouseX, mouseY, delta);
		if (adresse.isFocused()) {
			g.fill(adresse.getX() - 1, adresse.getY() + adresse.getHeight(), adresse.getX() + adresse.getWidth() + 1,
					adresse.getY() + adresse.getHeight() + 1, ACCENT);
		}
	}

	private String etat() {
		if (erreur != null) {
			return erreur;
		}
		MCEFApi.Initialization init = MCEFApi.initialize();
		float p = init.getPercentage();
		String pourcent = p >= 0 ? " " + Math.round(p) + " %" : "";
		return switch (init.getStage()) {
			case NOT_STARTED -> Langue.t("Préparation de Chromium…", "Preparing Chromium…");
			case DOWNLOADING -> Langue.t("Téléchargement de Chromium…", "Downloading Chromium…") + pourcent;
			case EXTRACTING -> Langue.t("Extraction de Chromium…", "Extracting Chromium…") + pourcent;
			case INSTALL -> Langue.t("Installation de Chromium…", "Installing Chromium…") + pourcent;
			case INITIALIZING, DONE -> Langue.t("Démarrage du navigateur…", "Starting the browser…");
		};
	}

	// --- Souris et clavier : ce qui tombe sur la page va au navigateur ---

	private MouseButtonEvent versPage(MouseButtonEvent e) {
		double s = echelle();
		return new MouseButtonEvent((e.x() - pageX()) * s, (e.y() - pageY()) * s, e.buttonInfo());
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent evenement, boolean double_) {
		if (navigateur != null && dansLaPage(evenement.x(), evenement.y())) {
			adresse.setFocused(false);
			setFocused(null);
			navigateur.setFocus(true);
			saisiePage(true);
			navigateur.onMouseClicked(versPage(evenement), double_);
			return true;
		}
		return super.mouseClicked(evenement, double_);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent evenement) {
		if (navigateur != null) {
			navigateur.onMouseReleased(versPage(evenement));
		}
		return super.mouseReleased(evenement);
	}

	@Override
	public void mouseMoved(double x, double y) {
		if (navigateur != null) {
			double s = echelle();
			navigateur.onMouseMoved((int) ((x - pageX()) * s), (int) ((y - pageY()) * s));
		}
	}

	@Override
	public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
		if (navigateur != null && dansLaPage(x, y)) {
			double s = echelle();
			// Un cran de molette ne fait bouger Chromium que de quelques pixels : on l'envoie plusieurs fois.
			int px = (int) ((x - pageX()) * s);
			int py = (int) ((y - pageY()) * s);
			int repetitions = Math.max(1, (int) Math.round(Math.abs(vertical) * 12));
			for (int i = 0; i < repetitions; i++) {
				navigateur.onMouseScrolled(px, py, vertical);
			}
			return true;
		}
		return super.mouseScrolled(x, y, horizontal, vertical);
	}

	@Override
	public boolean keyPressed(KeyEvent evenement) {
		int touche = evenement.key();
		if (adresse.isFocused()) {
			if (touche == InputConstants.KEY_RETURN || touche == InputConstants.KEY_NUMPADENTER) {
				charger(adresse.getValue());
				return true;
			}
			if (touche == InputConstants.KEY_ESCAPE) {
				adresse.setFocused(false);
				setFocused(null);
				return true;
			}
			return super.keyPressed(evenement);
		}
		if (touche == InputConstants.KEY_ESCAPE) {
			onClose();
			return true;
		}
		if (navigateur != null) {
			navigateur.onKeyPressed(evenement);
			return true;
		}
		return super.keyPressed(evenement);
	}

	@Override
	public boolean keyReleased(KeyEvent evenement) {
		if (!adresse.isFocused() && navigateur != null) {
			navigateur.onKeyReleased(evenement);
			return true;
		}
		return super.keyReleased(evenement);
	}

	@Override
	public boolean charTyped(CharacterEvent evenement) {
		if (!adresse.isFocused() && navigateur != null) {
			navigateur.onCharTyped(evenement);
			return true;
		}
		return super.charTyped(evenement);
	}

	@Override
	public boolean isInputCaptured() {
		return navigateur != null && !adresse.isFocused();
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void removed() {
		saisiePage(false);
		if (navigateur != null) {
			NavigateurConfig.retenir(navigateur.getCefBrowser().getURL());
			navigateur.close();
			navigateur = null;
		}
		super.removed();
	}
}
