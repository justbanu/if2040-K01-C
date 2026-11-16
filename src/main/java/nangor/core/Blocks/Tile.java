public abstract class Tile{

    public abstract char getSymbol(); // # indestruct, D destruct, R reinforced, . walkable

    public abstract boolean isWalkable();

    public abstract boolean blocksExplosion();

    public void onExplosion(BombType type){
        //yg mledug2 aja
    }
}