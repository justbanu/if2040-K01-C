package nangor.core.map;

/** Area pertarungan boss, batas inklusif. */
public record Arena(int left, int top, int right, int bottom) {
    public boolean contains(Position p) {
        return p.x() >= left && p.x() <= right && p.y() >= top && p.y() <= bottom;
    }
}
