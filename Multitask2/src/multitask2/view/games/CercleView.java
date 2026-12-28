package multitask2.view.games;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.util.Objects;

import multitask2.model.games.Cercle;

public class CercleView implements GameView {
	
	/** État du mini-jeu d'esquive lu pour produire le dessin. */
	private final Cercle cercle;
	
	public CercleView(Cercle cercle) {
		Objects.requireNonNull(cercle);
		this.cercle = cercle;
		super();
	}
	
	/**
	 * Dessine le cercle du joueur ainsi que tous les missiles du jeu.
	 * Les coordonnées du modèle sont mises à l'échelle pour tenir dans le rectangle fourni.
     *
     * @param graphics contexte graphique à utiliser
     * @param area     zone disponible pour le dessin
     * @throws NullPointerException si {@code graphics}, le jeu associé ou
     *                              {@code area} est nul
	 */
	@Override
	public void render(Graphics2D graphics, Rectangle area) {
		GameView.checkInput(graphics, cercle, area);
		
		// On détermine une échelle pour avoir un carré de jeu et évité les déformation
		var scaleX = area.width / Cercle.WIDTH;
		var scaleY = area.height / Cercle.HEIGHT;
		var scale = Math.min(scaleX, scaleY);
		
		// On dessine le cercle
		// Coorodonnées du point en haut à gauche du rectangle qui encadre le cercle, utilisé pour "drawArc"
		var cercleX = area.x + (area.width / 2) - (Cercle.CERCLE_RADIUS * scale);
		var cercleY = area.y + (area.height / 2) - (Cercle.CERCLE_RADIUS * scale);
		
		graphics.setColor(new Color(180, 140, 90));
		graphics.drawArc((int) cercleX, 
						 (int) cercleY, 
						 (int) (Cercle.CERCLE_RADIUS * 2 * scale), 
						 (int) (Cercle.CERCLE_RADIUS * 2 * scale), 
						 (int) cercle.cercleOpening(), 
						 360 - Cercle.CERCLE_ANGLE_SIZE);
		
		// On dessine les missiles
		graphics.setColor(new Color(230, 90, 90));
		for (Cercle.Missile m : cercle.missiles()) {
			var mx = (int) (area.x + (area.width - area.height) / 2 + m.abscisse() * scale);
			var my = (int) (area.y + m.ordonnee() * scale);
			graphics.fillOval(mx-5, my-5, 10, 10);
		}
		
	}

}
