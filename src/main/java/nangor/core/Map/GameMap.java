import java.util.*;
import javax.swing.text.Position;

public class GameMap {

    public static final int WIDTH = 14;
    public static final int HEIGHT = 10;

    private final Tile[][] grid;
    private final Position playerSpawn;
    private final List<Position> enemySpawns;
    private final Position bossSpawn;
    private final Position exit;

    public GameMap(Tile[][] grid, Position playerSpawn, List<Position> enemySpawns,
                   Position bossSpawn, Position exit) {
        this.grid = grid;
        this.playerSpawn = playerSpawn;
        this.enemySpawns = List.copyOf(enemySpawns);
        this.bossSpawn = bossSpawn;
        this.exit = exit;
    }

    public Position getPlayerSpawn(){ 
        return playerSpawn; 
    }

    public List<Position> getEnemySpawns(){ 
        return enemySpawns; 
    }

    public Position getBossSpawn(){ 
        return bossSpawn; 
    }

    public Position getExit() { 
        return exit; 
    }

    public boolean inBounds(Position p){
        // x < width && y < height
        return false;
    }

    public Tile getTile(Position p){
        return grid; //TODO
    }
}