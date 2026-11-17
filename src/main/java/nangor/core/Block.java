package nangor.core;
import java.util.Optional;
import java.util.random.RandomGenerator;

enum Block {
    INDESTRUCTIBLE('#'),
    DESTRUCTIBLE('D'),
    REINFORCED('R');

    final char symbol;

    Block(char symbol) {
        this.symbol = symbol;
    }

    boolean destroyedBy(BombType type) {
        return this == DESTRUCTIBLE
                || (this == REINFORCED && type == BombType.PUMPED);
    }

    Optional<PowerUpType> rollPowerUp(RandomGenerator random) {
    if (this != DESTRUCTIBLE || random.nextDouble() >= 0.30) {
        return Optional.empty();
    }

    PowerUpType[] types = PowerUpType.values();
    return Optional.of(types[random.nextInt(types.length)]);
}
}

/* abangku abang sol
this itu blok yang sedang diperiksa. || artinya atau, && artinya dan. Hasilnya true kalau bloknya DESTRUCTIBLE,
atau kalau bloknya REINFORCED dan bomnya PUMPED. Untuk INDESTRUCTIBLE, kedua kondisi bernilai false.
Nanti engine pakai hasil ini untuk memutuskan apakah blok perlu dihapus dari map.
*/