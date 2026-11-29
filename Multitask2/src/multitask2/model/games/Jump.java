package multitask2.model.games;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import com.github.forax.zen.KeyboardEvent.Key;

//import jdk.javadoc.internal.doclets.toolkit.resources.doclets;
import multitask2.controller.Input;
import multitask2.model.Game;

/**
 * Mini-jeu d'esquive : le joueur contrôle un demi-cercle
 * pour éviter des trous au sol en sautant part dessus.
 *  
 * <p>
 * La vitesse de déplacement et la cadence d'apparition des trous augmentent avec la
 * difficulté. Une chute du joueur dans un trou
 * met fin à la partie.
 * </p>
 */
public final class Jump implements Game {
	
	/** Abscisse de l'aire de jeu dans les coordonnées du modèle. */
	public static final double WIDTH = 100;
	/** Ordonné de l'aire de jeu dans les coordonnées du modèle. */
	public static final double HEIGHT = 100;
	/** Ordonnée pour les plateformes / trous */
	public static final double BASE_HEIGHT = HEIGHT / 5;
	/** Diamètre (taille) du demi-cercle */
	public static final int CERCLE_SIZE = 5;
	/** Abscisse du demi-cercle */
	public static final double CERCLE_ABSCISSA = 5;
	
	/** Longueur maximale d'un trou */
	private static final int HOLE_MAX_LENGTH = 10; // 2 * CERCLE_DIAMETE
	/** Vitesse de déplacement initiale des trous, en unité par seconde */
	private static final int BASE_HOLE_SPEED = 20;
	/** Vitesse de déplacement vertical du demi-cercle */
	private static final double BASE_CERCLE_VERTICAL_SPEED = 1;
	/** Hauteur maximal atteinte lorsque le joueur saute */
	private static final double CERCLE_MAX_HEIGHT = BASE_HEIGHT * 2.5;
	/** Inetrvale initiale d'apparition entre deux trou */
	private static final double BASE_SPAWN_INTERVAL = 5;
	
	/**
	 * Trou se déplaçant horizontalement sur la plateforme de jeu
	 * 
	 * @param begin abcsisse du bord gauche du trou
	 * @param size  taille du trou
	 */
	public record Hole(double begin, double size) {
		
		/**
		 * Crée un trou déplacé horizontalement en fonction d'une distance
		 * 
		 * @param dx déplacement horizontal à ajouter à la position courante
		 * @return   nouvelle valeur immuable représentant le trou déplacé
		 */
		private Hole moveHole(double dx) {
			double newBegin;
			double newSize;
			if (begin == 0) { // trou tout à gauche qui dois rétréssir avant de disparaitre
				if (size - dx < 0) {
					newSize = 0;
				} else {
					newSize = size - dx;
				}
			} else if (begin > WIDTH - HOLE_MAX_LENGTH) { // trou tout à droite qui dois s'agrandir avant d'ateindre ça taille max
				if (size + dx > HOLE_MAX_LENGTH) {
					newSize = HOLE_MAX_LENGTH;
				} else {
					newSize = size + dx;
				}
			} else { // Trou à taille maximal qui est la même que celle à la position précédente
				newSize = size;
			}
			if (begin - dx < 0) {
				newBegin = 0;
			} else {
				newBegin = begin - dx;
			}
			return new Hole(newBegin, newSize);
		}
		
		/**
		 * Vérifie si le demi-cercle est aligné avec se trou AU NIVEAU DES ABSCISSE (pas des ordonnées)
		 * 
		 * @return {@code true} si le joueur est aligné avec se trou ; {@code false} sinon
		 */
		private boolean cercleInHole() {
			return Game.isInBoundsDouble(CERCLE_ABSCISSA, begin, begin + size) && 
				   Game.isInBoundsDouble(CERCLE_ABSCISSA + CERCLE_SIZE, begin, begin + size);
		}
	}
	
	// Attributs d'un objet "Jump"
	
	/** Ordonnée du demi-cercle */
	private double height;
	/** Booléen pour savoir si le joueur peut sauter */
	private boolean canJump;
	/** Booléen pour savoir si le joueur monte (lors d'un saut) */
	private boolean goingUp;
	/** Liste de tout les trous présent sur la platforme */
	private final List<Hole> holes;
	/** Temps restant avant la prochaine apparition d'un trou, en secondes */
	private double spawnTimer;
	/** Générateur aléatoire utilisé pour faire apparaitre un nouveau trou */
	private Random random;
	
	/**
	 * Crée les attributs pour le jeu "Jump" avec le joueur posé sur la plateforme
	 */
	public Jump() {
		this.height = BASE_HEIGHT;
		this.canJump = true;
		this.goingUp = false;
		this.holes = new ArrayList<Jump.Hole>();
		this.spawnTimer = BASE_SPAWN_INTERVAL;
		this.random = new Random();
		super();
		
	}
	
	/**
	 * Traite le mouvement du joueur (saut ou chute), fait apparaitre
	 * les trous et vérifie si le joueur est tombé dans un trou
	 *
	 * @param dt         durée du pas de simulation, en secondes
	 * @param input      état des entrées clavier
	 * @param difficulty niveau de difficulté global
	 * @return {@code true} si aucun missile n'a atteint le bord droit sur la rangée
	 *         du joueur, {@code false} en cas de collision
	 * @throws IllegalArgumentException si {@code dt} ou {@code difficulty} est
	 *                                  négatif
	 * @throws NullPointerException     si {@code input} est {@code null}
	 */
	@Override
	public boolean update(double dt, Input input, double difficulty) {
		Game.checkInput(dt, input, difficulty);
		
		readInput(input);
		spawnHole(dt, difficulty);
		moveHoles(dt, difficulty);
		return checkAndMoveCercle(dt, difficulty);
	}
	
	/**
	 * Lance la séquence de saut lorsque la touche "MAJ" vient d'être pressé
	 * et que le joueur peu sauter (cad qu'il n'est pas dans les aire)
	 * 
	 * @param input état des entrées clavier
	 */
	private void readInput(Input input) {
	    if (input.isKeyJustPressed(Key.SHIFT) && canJump) {
	    	goingUp = true;
	    	canJump = false;
	    }
	}
	
	/**
	 * Fais apparaitre un trou du côté droit de l'aire de jeu
	 * 
	 * @param dt         durée du pas de simulation, en secondes
	 * @param difficulty niveau de difficulté global
	 */
	private void spawnHole(double dt, double difficulty) {
		var spawnInterval = Math.max(1, random.nextDouble(BASE_SPAWN_INTERVAL));
	    spawnTimer -= dt;
	    if (spawnTimer < 0) {
	    	holes.add(new Hole(WIDTH - 1, 1.0));
	    	spawnTimer = spawnInterval;
	    }
	}
	
	/**
	 * Déplace chaque trou à la vitesse déterminé par la difficulté
	 * et supprime se qui sont sortie de l'écran
	 * 
	 * @param dt         durée du pas de simulation, en secondes
	 * @param difficulty niveau de difficulté global
	 */
	private void moveHoles(double dt, double difficulty) {
		var holeSpeed = BASE_HOLE_SPEED + difficulty * 2;
		holes.replaceAll(h -> h.moveHole(holeSpeed * dt));
		holes.removeIf(h -> h.begin == 0.0 && h.size == 0.0);
	}
	
	/**
	 * Vérifie si le joueur est aligné avec un trou AU NIVEAU DES ABSCISSES (pas des ordonnées)
	 * 
	 * @return {@code true} si le joueur est aligné avec un trou ; {@code false} sinon
	 */
	private boolean cercleInHoles() {
		return holes.stream().anyMatch(h -> h.cercleInHole());
	}
	
	/**
	 * Fait monter le demi-cercle jusqu'à la taille maximale lors d'un saut
	 * 
	 */
	private void JumpUp(double dt, double difficulty) {
		height = height + BASE_CERCLE_VERTICAL_SPEED;
		if (height > CERCLE_MAX_HEIGHT) {
			height = CERCLE_MAX_HEIGHT;
		}
		// Si le cercle a atteint la hauteur max pour le saut, on arrête de monter
		if (height == CERCLE_MAX_HEIGHT) {
			goingUp = false;
		} 
	}
	
	/**
	 * Gère les déplacements du cercle et vérifie si il est tombé dans un trou
	 * 
	 * @param dt         durée du pas de simulation, en secondes
	 * @param difficulty niveau de difficulté global
	 * @return           {@code false} si le joueur est tombé dans un trou et que le jeu est perdu ; {@code true} sinon
	 */
	private boolean checkAndMoveCercle(double dt, double difficulty) {
		// Partie de la monté du saut
		if (goingUp) { 
			JumpUp(dt, difficulty);
			return true;
		} 
		// Partie de la descente à cause de la gravité (après monté du saut ou sans saut)
		height = height - (BASE_CERCLE_VERTICAL_SPEED);
		// Si on est encore dans les aire au dessus du sol, la partie continue
		if (height >= BASE_HEIGHT) {
			return true;
		}
		// Si on est en train de traverser la platemforme mais que l'on n'est pas dans un trou, on reviens sur la platforme
		if (!cercleInHoles()) {
			height = BASE_HEIGHT;
			canJump = true;
			return true;
		}
		// On est dans un trou, la partie est perdu
		return false;
	}
	
	public double height() {
		return height;
	}
	
	public List<Hole> holes() {
		return Collections.unmodifiableList(holes);
	}
}
