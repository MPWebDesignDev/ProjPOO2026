package objects;

import pt.iscte.poo.utils.Direction;
import pt.iscte.poo.utils.Point2D;

public class Bomb extends MovableObject{

    private int ticksToDetonate = 10;
    private boolean exploded = false;
    private boolean fuseLit = false;

    public Bomb(String name, Point2D point2D) {
        super(name, point2D);
    }

    @Override
    public boolean canMove(BoxRules rules) {
        return !exploded;
    }

    public boolean tickExplode(){//Allows for ticks to be counted down as the timer goes on, exploding after 10 ticks
        if(!fuseLit || exploded){
            return false;
        }
        ticksToDetonate--;
        if(ticksToDetonate <= 0){
            exploded = true;
            return true;
        }
        return false;
    }

    public boolean isExploded(){
        return exploded;
    }

    public boolean isFuseLit(){
        return fuseLit;
    }

    public  int getTicksToDetonate(){
        return ticksToDetonate;
    }

    public void igniteBomb() { //Called upon when user directly touches the bomb!
        if (!fuseLit && !exploded) {
            fuseLit = true;
            ticksToDetonate = 10;
        }
    }

    public boolean pushIndirectly(Direction d) { //Allows user to push the bomb without lighting it
        if (exploded) {
            return false;
        }
        return super.move(d);
    }


    @Override
    public String getName() {
        return "bomb";
    }

    @Override
    public Point2D getPosition() {
        return super.getPosition();
    }

    @Override
    public int getLayer() {
        return 11;
    }
}
