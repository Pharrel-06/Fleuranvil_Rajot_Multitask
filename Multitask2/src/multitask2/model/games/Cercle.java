package multitask2.model.games;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import com.github.forax.zen.KeyboardEvent.Key;

import multitask2.controller.Input;
import multitask2.model.Game;

/**
 * Mini jeu Cercle : le joueur doit faire tourner un cercle
 * pour éviter une colision avec des missiles qui 
 * arrivent de l'extérieur
 * <p>
 * La touche A fais tourner le cercle à gauche et
 * E à droite
 * </p>
 */
public final class Cercle implements Game{
	
	/** Abscisse de l'aire de jeu dans les coordonnées du modèle. */
	public static final double WIDTH = 100;
	/** Ordonné de l'aire de jeu dans les coordonnées du modèle. */
	public static final double HEIGHT = 100;
	/** Rayon du cercle */
	public static final int CERCLE_RADIUS = 10;
	/** Taille en degrés de l'ouverture du cercle */
	public static final int CERCLE_ANGLE_SIZE = 90;
	
	/** Timer avant première apparition d'un missile */
	private static final double INITIAL_SPAWN_TIMER = 2;
	/** Intervale d'apparition entre deux missile sans modificateur */
	private static final double BASE_SPAWN_INTERVAL = 10;
	/** Distance d'apparition d'un missile par rapport au centre */
	private static final double BASE_SPAWN_DISTANCE = 50;
	/** Vitesse initiale d'un missile, en unité par seconde */
	private static final double BASE_MISSILE_SPEED = 5;
	/** Modificateur sur l'intervalle d'apparition des missiles */
	private static final double SPAWN_MODIFIER = 0.5;
	/** Modificateur sur la vitesse des missiles */
	private static final double SPEED_MODIFIER = 1.5;
	/** Vitesse de rotation du cercle, en degrés par seconde */
	private static final double CERCLE_ROTATION_SPEED = 150;
	
	
	/**
	 * Missile se déplaçant vers le cercle au centre
	 * 
	 * @param angle angle d'approche vers le centre (0° en à 3h, 90° à 12h...)
	 * @param distance distancle entre le missile et le centre du cercle
	 */
	public record Missile(int angle, double distance) {
		
		public Missile {
			if (angle < 0 || angle >= 360) {
				throw new IllegalArgumentException("invalid angle");
			}
			if (distance < 0) {
				throw new IllegalArgumentException("invalid distance");
			} 
		}
		
		/**
		 * Calcule l'abscisse du missile dans le repère pour l'affichage.
		 * Formule utilisé : xm = xc + distance * cos(angleRadian)
		 * avec xc le centre du cercle
		 * 
		 * @return l'abscisse xm du missile 
		 */
		public double abscisse() {
			var angleRadian = angle * (Math.PI / 180);
			return (WIDTH / 2) + distance * Math.cos(angleRadian);
		}
		
		/**
		 * Calcule l'ordonnée du missile dans le repère pour l'affichage.
		 * Formule utilisé : ym = yc - distance * sin(angleRadian)
		 * avec yc le centre du cercle. On fais "-" parce que le repère de 
		 * zen va du haut vers le bas
		 * 
		 * @return l'ordonnée ym du missile 
		 */
		public double ordonnee() {
			var angleRadian = angle * (Math.PI / 180);
			return (HEIGHT / 2) - distance * Math.sin(angleRadian);
		}
		
		/**
		 * Crée un missile déplacé vers le cercle en fonction d'une distance
		 * 
		 * @param   dx distance du déplacement
		 * @return	nouvelle valeur immuable représentant le missile déplacé
		 */
		private Missile moveMissile(double dx) {
			return new Missile(angle, distance - dx);
		}
		
		/**
		 * Indique si un missile est entré dans la surface du cercle
		 * 
		 * @return {@code true} si le missile est dans la surface, {@code false} sinon
		 */
		private boolean missileInCercle() {
			return distance <= CERCLE_RADIUS;
		}
		
		/**
		 * Vérifie si un missile est entré en collision avec la bordure du cercle
		 * 
		 * @param cercleOpening angle à partir duquel l'ouverture du cercle commence (et continue dans le sens horaire)
		 * @return {@code true} si le missile touche le cercle, {@code false} sinon
		 */
		private boolean missileCollision(int cercleOpening) {
			// Si le cercle n'a pas encore atteint le cercle, il n'y a pas de collision
			if (distance > CERCLE_RADIUS) {
				return false;
			}
			// Valeur en dégrès de la fin de l'ouverture du cercle
			var cercleEnding = Math.floorMod(cercleOpening - CERCLE_ANGLE_SIZE, 360);
			// Cas général où la plage d'ouverture du cercle ne passe pas par 0°
			if (cercleOpening > cercleEnding) {
				/**
				 * Si le missile est dans l'ouverture, il n'y a pas collision. On renvoie false
				 * Dans le cas contraire, on renvoie true
				 */
				return !Game.isInBounds(angle, cercleEnding, cercleOpening);
			}
			/**
			 * Cas où l'ouverture passe part 0° (à 3h)
			 * Si la condition est vrai, il y a collision et on renvoie true.
			 * Sinon on renvoi false
			 */
			return angle > cercleOpening && angle < cercleEnding;
		}
	}
	
	// Attributs d'un objet "Cercle"
	
	/** Degrés à partir duquel l'ouverture du cercle commence, elle s'étant dans le sens horaire */
	private int cercleOpening;
	/** Liste avec tous les missiles */
	private List<Missile> missiles;
	/** Temps restant avant la prochaine apparition d'un trou, en secondes */
	private double spawnTimer;
	/** Générateur aléatoire utilisé pour faire apparaitre un nouveau missile */
	private Random random;
	
	/**
	 * Crée le jeu avec l'ouverture du cercle vers le haut de la fenêtre
	 */
	public Cercle() {
		this.cercleOpening = 90 + (CERCLE_ANGLE_SIZE / 2);
		this.missiles = new ArrayList<Cercle.Missile>();
		this.spawnTimer = INITIAL_SPAWN_TIMER;
		this.random = new Random();
	}
	
	/**
	   * Fait tourner les cercles, fait apparaitre et bouger les missiles
	   * et vérifie si l'un d'entre eux entre en collision avec le cercle
	   *
	   * @param dt         durée du pas de simulation, en secondes
	   * @param input      état des entrées clavier
	   * @param difficulty niveau de difficulté global
	   * @return {@code true} si aucun missile n'est entré en collision avec
	   *         le cercle, {@code false} en cas de collision
	   * @throws IllegalArgumentException si {@code dt} ou {@code difficulty} est
	   *                                  négatif
	   * @throws NullPointerException     si {@code input} est {@code null}
	   */
	@Override
	public boolean update(double dt, Input input, double difficulty) {
		Game.checkInput(dt, input, difficulty);
		
		readInput(dt, input);
		spawnMissile(dt, difficulty);
		moveMissiles(dt, difficulty);
		return checkCollision();
	}
	
	/**
	   * Fait tourner le cercle en dans le sens horaire/anti-horaire en réponse
	   * à un appuis sur la touche A ou E.
	   *
	   * @param input état des entrées clavier
	   */
	private void readInput(double dt, Input input) {
		var dir = (input.isKeyDown(Key.A) ? 1 : 0) + (input.isKeyDown(Key.E) ? -1 : 0);
		if (dir != 0) {
			cercleOpening = (int) (cercleOpening + (dir * CERCLE_ROTATION_SPEED * dt));
			cercleOpening = Math.floorMod(cercleOpening, 360);
		}
	}
	
	/**
	 * Gère l'apparition des missiles de manière aléatoire
	 * 
	 * @param dt		 durée du pas de simulation, en secondes
	 * @param difficulty niveau de difficulté global
	 */
	private void spawnMissile(double dt, double difficulty) {
		var spawnInterval = Math.max(3, random.nextDouble(BASE_SPAWN_INTERVAL) - difficulty * SPAWN_MODIFIER);
	    spawnTimer -= dt;
	    if (spawnTimer < 0) {
	    	missiles.add(new Missile(random.nextInt(360), BASE_SPAWN_DISTANCE));
	    	spawnTimer = spawnInterval;
	    }
	}
	
	/**
	 * Déplace tous les missiles en fonction d'une vitesse qui augmente 
	 * au fil du temps
	 * 
	 * @param dt		 durée du pas de simulation, en secondes
	 * @param difficulty niveau de difficulté global
	 */
	private void moveMissiles(double dt, double difficulty) {
		var missileSpeed = BASE_MISSILE_SPEED + difficulty * SPEED_MODIFIER; // Ajout d'un coefficient pour l'augmentation de la vitesse
		missiles.replaceAll(m -> m.moveMissile(missileSpeed * dt));
	}
	
	/**
	 * Vétifie si il y a au moins un missile qui est entré en
	 * collision avec le cercle. Si aucun d'entre n'est trouvé,
	 * on supprime ceux qui sont inutile.
	 * 
	 * @return {@code true} si aucune collision, {@code false} sinon
	 */
	private boolean checkCollision() {
		if (missiles.stream().anyMatch(m -> m.missileCollision(cercleOpening)) ) {
			return false;
		}
		missiles.removeIf(m -> m.missileInCercle());
		return true;
	}
	
	public double cercleOpening() {
		return cercleOpening;
	}
	
	public List<Missile> missiles() {
		return Collections.unmodifiableList(missiles);
	}

}
