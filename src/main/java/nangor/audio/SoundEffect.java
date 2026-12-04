package nangor.audio;

/** Setiap efek adalah deretan nada pendek yang disintesis saat dipakai: PCM 16-bit mono. */
public enum SoundEffect {
    PLACE(Wave.SQUARE, 60, 220),
    KICK(Wave.SQUARE, 40, 330, 440),
    EXPLOSION(Wave.NOISE, 90, 900, 500, 250),
    BOSS_WARNING(Wave.SQUARE, 110, 180, 0, 180),
    ENEMY_DOWN(Wave.SQUARE, 60, 523, 392, 262),
    HURT(Wave.SQUARE, 90, 200, 130),
    POWER_UP(Wave.SINE, 70, 523, 659, 784),
    WIN(Wave.SINE, 140, 523, 659, 784, 1047),
    LOSE(Wave.SINE, 180, 392, 330, 262, 196);

    private enum Wave { SINE, SQUARE, NOISE }

    public static final int SAMPLE_RATE = 22_050;
    private static final double VOLUME = 0.18;

    private final Wave wave;
    private final int noteMillis;
    private final int[] notes;

    SoundEffect(Wave wave, int noteMillis, int... notes) {
        this.wave = wave;
        this.noteMillis = noteMillis;
        this.notes = notes;
    }

    /** Byte little-endian; frekuensi 0 berarti jeda. Untuk NOISE frekuensi menentukan kekasaran derau. */
    public byte[] pcm() {
        int perNote = SAMPLE_RATE * noteMillis / 1000;
        byte[] data = new byte[perNote * notes.length * 2];
        java.util.Random noise = new java.util.Random(1);
        double held = 0;
        for (int n = 0; n < notes.length; n++) {
            for (int i = 0; i < perNote; i++) {
                double phase = (double) i * notes[n] / SAMPLE_RATE;
                double value = 0;
                if (notes[n] > 0) {
                    switch (wave) {
                        case SINE -> value = Math.sin(2 * Math.PI * phase);
                        case SQUARE -> value = phase % 1 < 0.5 ? 0.6 : -0.6;
                        case NOISE -> {
                            if (i % Math.max(1, SAMPLE_RATE / (notes[n] * 4)) == 0) {
                                held = noise.nextDouble() * 2 - 1;
                            }
                            value = held;
                        }
                    }
                }
                double fade = 1 - (double) i / perNote;
                int sample = (int) (value * fade * VOLUME * Short.MAX_VALUE);
                int at = (n * perNote + i) * 2;
                data[at] = (byte) sample;
                data[at + 1] = (byte) (sample >> 8);
            }
        }
        return data;
    }
}
