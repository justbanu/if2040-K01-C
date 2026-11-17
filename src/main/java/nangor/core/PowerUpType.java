package nangor.core;

public enum PowerUpType {
    BOMB_UP('+'),
    FIRE_UP('f'),
    SPEED_UP('s'),
    REMOTE('r'),
    HEART('h');

    public final char symbol;

    PowerUpType(char symbol) {
        this.symbol = symbol;
    }
}

/*
penjelasan <3
enum menyimpan lima jenis power-up yang dikenal game. Contohnya, FIRE_UP('f') 
mendefinisikan jenis item dan simbolnya di terminal. Constructor menerima 'f',
lalu this.symbol = symbol menyimpannya. Nanti Player.java membaca jenis item yang
diambil dan menerapkan efeknya, seperti menambah jangkauan bom.
*/