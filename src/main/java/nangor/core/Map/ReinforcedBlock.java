package nangor.core.map;

import nangor.core.BombType;

/**
 * Green garden unique block: hanya bisa dihancurkan oleh Pumped Bomb
 * Normal Bomb & Remote Bomb tidak mempan, tapi ledakannya tetap berhenti
 */
public class ReinforcedBlock extends DestructibleBlock {

    @Override
    public char getSymbol() {
        // Field `destroyed` milik parent bersifat private, jadi pakai isWalkable():
        // walkable = sudah hancur.
        if (isWalkable()) {
            return '.';
        }
        return 'R';
    }

    @Override
    public void onExplosion(BombType type) {
        if (type == BombType.PUMPED) { // hanya Pumped Bomb yang bisa menghancurkan
            destroy();
        }
    }
}
