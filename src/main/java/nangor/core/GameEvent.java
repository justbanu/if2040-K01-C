package nangor.core;

/** Kejadian penting yang disiarkan lewat {@link EventBus} (pola Observer). */
public sealed interface GameEvent {
    record EnemyDefeated(String name, int points) implements GameEvent { }
    record PlayerDamaged(int playerIndex, int livesLeft) implements GameEvent { }
    record BombExploded(BombType type, Position at) implements GameEvent { }
    record PowerUpCollected(int playerIndex, PowerUpType type) implements GameEvent { }
    record GameEnded(GameState result, int score, boolean coop) implements GameEvent { }
    record MapMakerRequested() implements GameEvent { }
    record ExitRequested() implements GameEvent { }
}
