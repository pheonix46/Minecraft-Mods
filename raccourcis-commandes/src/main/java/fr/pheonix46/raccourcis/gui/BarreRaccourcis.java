package fr.pheonix46.raccourcis.gui;

import net.minecraft.client.gui.components.AbstractWidget;

import java.util.List;

/** Disposition de la barre : lignes équilibrées, centrées, avec un séparateur avant les outils. */
public final class BarreRaccourcis {
	public static final int ESPACE = 3;
	private static final int ECART_OUTILS = 7;
	public static final int MARGE_CADRE = 4;

	private BarreRaccourcis() {
	}

	/**
	 * Place les boutons au-dessus de la ligne {@code bas}, centrés sur {@code centre}. Plusieurs lignes
	 * ont toutes à peu près le même nombre de boutons (13 boutons font 7 + 6, pas 12 + 1).
	 */
	public static void placer(int centre, int bas, Cadres cadre, List<? extends AbstractWidget> boutons, int premierOutil) {
		int pas = BoutonModerne.TAILLE + ESPACE;
		int total = boutons.size();
		int max = BarreConfig.maxParLigne();
		int lignes = Math.max(1, (total + max - 1) / max);
		int parLigne = Math.max(1, (total + lignes - 1) / lignes);
		int gauche = Integer.MAX_VALUE;
		int droite = Integer.MIN_VALUE;
		int sommet = Integer.MAX_VALUE;
		int fond = Integer.MIN_VALUE;
		cadre.separateur(-1, 0);
		for (int ligne = 0; ligne < lignes; ligne++) {
			int debutLigne = ligne * parLigne;
			int finLigne = Math.min(total, debutLigne + parLigne);
			boolean ecart = premierOutil > debutLigne && premierOutil < finLigne;
			int largeurLigne = (finLigne - debutLigne) * pas - ESPACE + (ecart ? ECART_OUTILS : 0);
			int x = centre - largeurLigne / 2;
			int y = bas - MARGE_CADRE - 3 - (lignes - ligne) * pas + ESPACE;
			for (int i = debutLigne; i < finLigne; i++) {
				if (ecart && i == premierOutil) {
					cadre.separateur(x - ESPACE + (ECART_OUTILS + ESPACE) / 2, y);
					x += ECART_OUTILS;
				}
				AbstractWidget bouton = boutons.get(i);
				bouton.setX(x);
				bouton.setY(y);
				x += pas;
				gauche = Math.min(gauche, bouton.getX());
				droite = Math.max(droite, bouton.getRight());
				sommet = Math.min(sommet, bouton.getY());
				fond = Math.max(fond, bouton.getBottom());
			}
		}
		if (total > 0) {
			cadre.entourer(gauche, sommet, droite, fond, MARGE_CADRE);
		}
	}
}
