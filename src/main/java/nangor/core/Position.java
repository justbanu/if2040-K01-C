package nangor.core;

/** Koordinat tile (x = kolom, y = baris), berbasis 0. Immutable. */
public record Position(int x, int y) {
    public Position translate(Direction d) { return new Position(x + d.dx, y + d.dy); }

    public Position translate(Direction d, int steps) { return new Position(x + d.dx * steps, y + d.dy * steps); }

    /** Nama lain {@link #translate(Direction)}; dipakai {@code Explosion}. */
    public Position step(Direction d) { return translate(d); }

    public int manhattan(Position other) { return Math.abs(x - other.x) + Math.abs(y - other.y); }

    public int chebyshev(Position other) { return Math.max(Math.abs(x - other.x), Math.abs(y - other.y)); }

    @Override public String toString() { return "(" + x + "," + y + ")"; }
}
