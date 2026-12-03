package nangor.core;

/** Posisi tile di grid (x = kolom, y = baris). */
public record Position(int x, int y) {

    /** Posisi 1 tile ke arah dir. */
    public Position translate(Direction dir) {
        return new Position(x + dir.getDx(), y + dir.getDy());
    }

    /** Jarak Manhattan: |dx| + |dy| (jumlah langkah 4 arah, tanpa memperhitungkan tembok). */
    public int manhattan(Position other) {
        return Math.abs(x - other.x) + Math.abs(y - other.y);
    }
}
