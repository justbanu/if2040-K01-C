package nangor.runtime;

import nangor.core.map.MapDefinition;
import nangor.core.map.MapValidationException;
import nangor.core.map.generator.Difficulty;
import nangor.core.map.generator.RandomMapGenerator;

/** Pilihan map pada menu terminal: bawaan, lalu acak mudah, normal, sulit, dan kembali ke bawaan. */
public final class MapRotation {
    /** Map yang dipilih beserta namanya untuk ditampilkan. */
    public record Choice(String name, MapDefinition map) { }

    public static final String ORIGINAL_NAME = "Green Garden asli";

    private final MapDefinition original;
    private Choice current;
    private long seed;
    private int index;

    public MapRotation(MapDefinition original, Choice initial, long seed) {
        this.original = original;
        this.current = initial;
        this.seed = seed;
        this.index = initial.map() == original ? 0 : Difficulty.values().length;
    }

    public static Choice random(long seed, Difficulty difficulty) throws MapValidationException {
        return new Choice("acak " + difficulty.label(), RandomMapGenerator.generate(seed, difficulty));
    }

    public Choice current() { return current; }

    public Choice next() throws MapValidationException {
        index = (index + 1) % (Difficulty.values().length + 1);
        current = index == 0 ? new Choice(ORIGINAL_NAME, original)
                : random(++seed, Difficulty.values()[index - 1]);
        return current;
    }
}
