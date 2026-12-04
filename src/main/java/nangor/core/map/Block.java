package nangor.core.map;

public enum Block {
    INDESTRUCTIBLE('#'), DESTRUCTIBLE('D'), REINFORCED('R');

    public final char symbol;

    Block(char symbol) {
        this.symbol = symbol;
    }

    /** @param piercing true untuk ledakan yang mampu menghancurkan struktur diperkuat */
    public boolean destroyedBy(boolean piercing) {
        return this == DESTRUCTIBLE || this == REINFORCED && piercing;
    }

    /** Block untuk simbol map, atau null bila simbol bukan block. */
    public static Block fromSymbol(char symbol) {
        for (Block block : values()) {
            if (block.symbol == symbol) {
                return block;
            }
        }
        return null;
    }
}
