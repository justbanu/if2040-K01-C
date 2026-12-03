package nangor.core.map.editor;

/**
 * Alat (jenis tile) yang bisa dipilih di Map Maker. Tiap alat punya simbol file map dan
 * nomor tombol. SUDAH JADI.
 */
public enum EditorTool {
    WALL('#', "Tembok", '1'),
    DESTRUCTIBLE('D', "Block hancur", '2'),
    REINFORCED('R', "Block Reinforced", '3'),
    FLOOR('.', "Lantai (hapus)", '4'),
    PLAYER('P', "Spawn Player", '5'),
    ENEMY('E', "Spawn Enemy", '6'),
    BOSS('B', "Spawn Boss", '7'),
    EXIT('X', "Pintu keluar", '8');

    private final char symbol;
    private final String label;
    private final char key;

    EditorTool(char symbol, String label, char key) {
        this.symbol = symbol;
        this.label = label;
        this.key = key;
    }

    public char symbol() { return symbol; }
    public String label() { return label; }
    /** Tombol angka untuk memilih alat ini (usulan, sesuaikan dengan KeyBindings tim). */
    public char key() { return key; }

    /** Cari alat dari tombol angka, atau null kalau tidak ada. */
    public static EditorTool fromKey(char key) {
        for (EditorTool t : values()) if (t.key == key) return t;
        return null;
    }
}
