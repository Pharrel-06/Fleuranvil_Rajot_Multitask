package multitask2.view.games;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.util.Objects;

import multitask2.model.games.Jump;
import multitask2.view.GeneralView;

/**
 * Vue graphique pour le mini-jeu {@link Jump} : dessine le demi-cercle du joueur
 * la plateforme et les trous
 */
public final class JumpView implements GameView {
	
	/** État du mini-jeu d'esquive lu pour produire le dessin. */
	private final Jump jumper;
	  
    /**
    * Crée une vue associée au mini-jeu fourni.
    *
    * @param jumper mini-jeu dont l'état doit être représenté
    * @throws NullPointerException si {@code jumper} est {@code null}
    */
	public JumpView(Jump jumper) {
	    Objects.requireNonNull(jumper);
	    this.jumper = jumper;
	    super();
	}
	
	private void drawSemiCercle(Graphics2D graphics, int x, int y, int longueur) {
		graphics.fillArc(x, y - longueur / 2, longueur, longueur, 0, 180);
	}
	
	/**
	 * Dessine la plateforme en bas, le demi-cercle et tous les trous. 
	 * Les coordonnées du modèle sont mises à l'échelle pour tenir dans le rectangle fourni.
     *
     * @param graphics contexte graphique à utiliser
     * @param area     zone disponible pour le dessin
     * @throws NullPointerException si {@code graphics}, le jeu associé ou
     *                              {@code area} est nul
	 */
	@Override
	public void render(Graphics2D graphics, Rectangle area) {
		GameView.checkInput(graphics, jumper, area);
		
		//IO.println("x = " + area.x + " y = " + area.y + " width = " + area.width + " height = " + area.height);
		var scaleX = area.width / Jump.WIDTH;
		var scaleY = area.height / Jump.HEIGHT;
		var platformeHeight = 10;
		var baseHeight = area.y + area.height - (int) (Jump.BASE_HEIGHT * scaleY);
		
		// On dessine la plateforme
		graphics.setColor(Color.GRAY);
	    graphics.fillRect(area.x, baseHeight, area.width, platformeHeight);
	    //IO.println("rec_x = " + area.x + " res_y = " + (area.y + area.height - (int) (Jump.BASE_HEIGHT * scaleX)));
	  	 	
	 	// On dessine les trous
	 	graphics.setColor(GeneralView.BACKGROUND);
	 	//IO.println(jumper.holes());
	 	for (Jump.Hole h : jumper.holes()) {
	 		var holeWidth = (int) (h.size() * scaleX);
	 		var holeX = area.x + (int) (h.begin() * scaleX);
	 		var holeY = baseHeight;
	 		//IO.println("holeX = " + holeX + " holeY = " + holeY);
	 		graphics.fillRect(holeX, holeY, holeWidth, platformeHeight);
	 	}
	 	
	    // On dessine le demi-cercle
	    var playerWidth = (int) (Jump.CERCLE_SIZE * scaleX);
	    var playerHeight = area.y + area.height - (int) (jumper.height() * scaleY);
	    var playerX = area.x + (int) (Jump.CERCLE_ABSCISSA * scaleX);
	    
	    //IO.println("playerX = " + playerX + " playerY = " + playerY);
	    
	 	graphics.setColor(Color.WHITE);
	 	drawSemiCercle(graphics, 
	 			      playerX, 
	 			      playerHeight, 
	 			      playerWidth);
	}

}
