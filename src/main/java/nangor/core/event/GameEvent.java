package nangor.core.event;

import nangor.core.GameState;
import nangor.core.bomb.BombType;
import nangor.core.enemy.AttackPattern;
import nangor.core.map.Position;
import nangor.core.map.PowerUpType;

/** Kejadian penting yang disiarkan engine; dipakai logging, dan kelak suara, efek, serta high score. */
public sealed interface GameEvent {
    record BombPlaced(long playerId, BombType type, Position at) implements GameEvent { }
    record BombKicked(Position from) implements GameEvent { }
    record BombExploded(BombType type, Position at) implements GameEvent { }
    record BossWarned(String boss, AttackPattern pattern) implements GameEvent { }
    record EnemyDefeated(String name, int points) implements GameEvent { }
    record PlayerDamaged(long playerId, int livesLeft) implements GameEvent { }
    record PowerUpCollected(long playerId, PowerUpType type) implements GameEvent { }
    record GameEnded(GameState result, int score, boolean cooperative, boolean pvp) implements GameEvent {
        public GameEnded(GameState result, int score, boolean cooperative) {
            this(result, score, cooperative, false);
        }
    }
}
