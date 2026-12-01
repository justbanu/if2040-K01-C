package nangor.core;

/** Item di lantai. Diambil saat pemain berdiri di tilenya. */
final class PowerUp extends Entity {
    final PowerUpType type;

    PowerUp(long id, Position position, PowerUpType type) {
        super(id, position);
        this.type = type;
    }
}
