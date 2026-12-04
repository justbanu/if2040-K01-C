package nangor.core;

import java.nio.file.Path;
import java.util.List;
import java.util.Random;
import nangor.core.bomb.Bomb;
import nangor.core.bomb.BombType;
import nangor.core.enemy.Enemy;
import nangor.core.entity.Player;
import nangor.core.map.Direction;
import nangor.core.map.MapDefinition;
import nangor.core.map.MapLoader;
import nangor.core.map.MapValidationException;
import nangor.core.map.Position;
import nangor.core.world.World;

/** Engine dengan jam buatan sehingga tes deterministik. */
final class Rig {
    private long nanos;
    final GameEngine game;

    Rig() { this(new Random(17)); }

    Rig(Random random) { game = new GameEngine(map(), random, () -> nanos); }

    static MapDefinition map() {
        try {
            return MapLoader.load(Path.of("config"));
        } catch (MapValidationException e) {
            throw new AssertionError(e);
        }
    }

    static Rig playing() {
        Rig rig = new Rig();
        rig.send(GameCommand.Action.START);
        return rig;
    }

    /** Permainan tanpa enemy hidup, untuk menguji satu aturan saja. */
    static Rig isolated() {
        Rig rig = playing();
        rig.killEnemies();
        return rig;
    }

    static Rig bonus(boolean cooperative, boolean kick) {
        Rig rig = new Rig();
        rig.game.configure(cooperative, kick);
        rig.send(GameCommand.Action.START);
        rig.killEnemies();
        return rig;
    }

    void killEnemies() { world().enemies().all().forEach(e -> e.damage(e.health())); }
    World world() { return game.session().world(); }
    Player player() { return world().primary(); }
    Player second() { return world().players().get(1); }
    Enemy enemy(int index) { return world().enemies().all().get(index); }
    GameSnapshot view() { return game.snapshot(); }

    void advance(long millis) {
        nanos += millis * 1_000_000;
        game.pulse();
    }

    void send(GameCommand command) { game.accept(command); }
    void move(Direction direction) { send(new GameCommand.Move(direction)); }
    void select(BombType type) { send(new GameCommand.Select(type)); }
    void place() { send(GameCommand.BombAction.PLACE); }
    void detonate() { send(GameCommand.BombAction.DETONATE); }

    Bomb addBomb(BombType type, Player owner, Position at) {
        Bomb bomb = type.create(world().newId(), owner, world().now());
        bomb.moveTo(at);
        world().bombs().add(bomb);
        return bomb;
    }

    void explode(Bomb bomb) { game.session().explosions().detonate(List.of(bomb)); }

    static Position at(int x, int y) { return new Position(x, y); }
}
