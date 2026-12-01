package nangor.core;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** Peta uji kecil yang terkendali + helper agar tes tidak bergantung pada timing nyata. */
final class TestSupport {
    static final List<String> ARENA = List.of(
            "##############",
            "#P..D.......X#",
            "#.#.#.#.#.#..#",
            "#............#",
            "#.#.#.#.#.#..#",
            "#..R.........#",
            "#.#.#.#.#.#..#",
            "#............#",
            "#E.E.E.E.E.B.#",
            "##############");

    private TestSupport() { }

    static Path writeMap(Path dir, List<String> rows) throws IOException {
        Path f = dir.resolve("arena.map");
        Files.write(f, rows);
        return f;
    }

    static GameEngine engine(Path dir, boolean coop) throws IOException {
        GameEngine e = new GameEngine(GameConfig.defaults().seed(7));
        if (!e.startGame(coop, writeMap(dir, ARENA))) throw new IllegalStateException(e.getError());
        return e;
    }

    /** Engine tanpa musuh hidup, supaya tes ledakan tidak terganggu. */
    static GameEngine quiet(Path dir, boolean coop) throws IOException {
        GameEngine e = engine(dir, coop);
        e.getEnemyManager().getEnemies().forEach(en -> en.takeDamage(999));
        return e;
    }

    static void run(GameEngine e, double seconds) {
        for (double t = 0; t < seconds - 1e-9; t += 0.05) e.update(0.05);
    }

    /** Menunggu cooldown gerak (300 ms) lalu berjalan satu tile. */
    static void step(GameEngine e, int player, Direction d) {
        run(e, 0.31);
        e.move(player, d);
    }

    static void step(GameEngine e, Direction d) { step(e, 0, d); }

    static Position pos(GameEngine e, int player) { return e.snapshot().player(player).pos(); }

    static int lives(GameEngine e, int player) { return e.snapshot().player(player).lives(); }

    static void hurt(GameEngine e, int player) {
        Player p = e.player(player);
        p.invulnerableUntil = 0;
        p.takeDamage();
        e.update(0.001); // engine memproses pengurangan nyawa
    }
}
