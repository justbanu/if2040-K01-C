package nangor.core;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import nangor.core.bomb.Bomb;
import nangor.core.enemy.Draco;
import nangor.core.enemy.Enemy;
import nangor.core.entity.Player;
import nangor.core.map.MapDefinition;
import nangor.core.map.Position;
import nangor.core.world.World;

/** Memproyeksikan World menjadi GameSnapshot, termasuk papan simbol F07.2. */
final class SnapshotFactory {
    private SnapshotFactory() { }

    static GameSnapshot empty(GameState state, String message) {
        return new GameSnapshot(state, List.of(), null, List.of(), List.of(), Set.of(), Set.of(), Set.of(),
                0, 0, (int) (World.TIME_LIMIT_MILLIS / 1000), message, "WAITING", null, 1, false,
                List.of(), List.of());
    }

    static GameSnapshot of(GameState state, World world, String message) {
        char[][] grid = new char[MapDefinition.HEIGHT][MapDefinition.WIDTH];
        for (char[] row : grid) {
            Arrays.fill(row, '.');
        }
        world.blocks().forEach((p, b) -> put(grid, p, b.symbol));
        if (world.map().exit() != null) {
            put(grid, world.map().exit(), 'X');
        }
        world.powerUps().forEach((p, power) -> put(grid, p, power.symbol));
        List<String> terrain = rows(grid);

        Draco boss = world.boss();
        Set<Position> flames = new HashSet<>();
        world.explosions().all().forEach(e -> flames.addAll(e.tiles()));
        // Arena PvP tidak memiliki Draco.
        Set<Position> warning = boss == null ? Set.of() : boss.warningTiles();
        Set<Position> attack = boss == null ? Set.of() : boss.attackTiles();
        warning.forEach(p -> put(grid, p, '!'));
        attack.forEach(p -> put(grid, p, '^'));
        flames.forEach(p -> put(grid, p, '*'));
        world.bombs().all().stream().filter(Bomb::armed).forEach(b -> put(grid, b.position(), b.type().symbol));

        List<GameSnapshot.EnemyView> enemies = new ArrayList<>();
        for (Enemy enemy : world.enemies().all()) {
            if (enemy.alive()) {
                put(grid, enemy.position(), enemy.symbol());
                enemies.add(new GameSnapshot.EnemyView(enemy.id(), enemy.position(), enemy.health(),
                        enemy.name().toUpperCase(Locale.ROOT), enemy.behavior()));
            }
        }
        List<Player> players = world.players();
        for (int i = 0; i < players.size(); i++) {
            Player player = players.get(i);
            if (player.alive()) {
                char first = player.invulnerable(world.now()) ? 'p' : 'P';
                put(grid, player.position(), i == 0 ? first : '2');
            }
        }
        List<GameSnapshot.BombView> bombs = world.bombs().all().stream()
                .map(b -> new GameSnapshot.BombView(b.position(), b.type(), b.range(), b.armed(), b.id(), b.sliding()))
                .toList();
        List<GameSnapshot.PlayerView> views = players.stream().map(p -> view(world, p)).toList();
        return new GameSnapshot(state, rows(grid), views.get(0), enemies, bombs, flames,
                warning, attack, world.score(), world.now(), world.secondsLeft(), message,
                boss == null ? GameSnapshot.PVP_STAGE : boss.stageName(), boss == null ? null : boss.lastPattern(),
                boss == null ? 1 : boss.phase(), boss != null && boss.vulnerable(world.now()), views, terrain);
    }

    private static GameSnapshot.PlayerView view(World world, Player player) {
        return new GameSnapshot.PlayerView(player.position(), player.lives(), player.bombCapacity(),
                world.map().pvp() ? world.armedBombsOwned(player) : world.bombsOwned(player), player.blastRange(), player.speed(), player.selected(),
                player.remoteUnlocked(), player.invulnerable(world.now()), player.shieldCooldown(world.now()));
    }

    private static void put(char[][] grid, Position p, char symbol) {
        grid[p.y()][p.x()] = symbol;
    }

    private static List<String> rows(char[][] grid) {
        return Arrays.stream(grid).map(String::new).toList();
    }
}
