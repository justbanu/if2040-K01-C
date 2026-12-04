package nangor.core.map;

/** Koordinat tile berbasis nol. */
public record Position(int x, int y) {
    public Position step(Direction direction) {
        return new Position(x + direction.dx, y + direction.dy);
    }

    /** Jarak Manhattan. */
    public int distance(Position other) {
        return Math.abs(x - other.x) + Math.abs(y - other.y);
    }

    public boolean alignedWith(Position other) {
        return x == other.x || y == other.y;
    }
}
