package nangor.core.map;

import nangor.core.BombType;

public abstract class Tile {

    /** Simbol untuk digambar di terminal: '#', 'D', 'R', '.' */
    public abstract char getSymbol();

    /** true kalau Player/Enemy boleh berdiri di sini SEKARANG. */
    public abstract boolean isWalkable();

    /** true kalau ledakan berhenti di sini SEKARANG. */
    public abstract boolean blocksExplosion();

    /**
     * Dipanggil saat ledakan mengenai tile ini. Default: tidak terjadi apa-apa
     * (lantai dan tembok tidak berubah). Block yang bisa hancur meng-override ini.
     */
    public void onExplosion(BombType type) {}
}
