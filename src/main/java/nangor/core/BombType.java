package nangor.core;

public enum BombType {
    NORMAL('o', 1),
    PUMPED('O', 2),
    REMOTE('@', 1);

    public final char symbol;
    public final int damage;

    BombType(char symbol, int damage) {
        this.symbol = symbol;
        this.damage = damage;
    }
}

/*
Polanya sama kayak PowerUpType, cuma sekarang tiap pilihan menyimpan dua nilai. 
Contohnya PUMPED('O', 2) berarti simbolnya O di terminal dan damage-nya 2 saat mengenai boss yang sedang rentan.
 Nanti NormalBomb, PumpedBomb, dan RemoteBomb yang menentukan kapan masing-masing bom meledak
*/