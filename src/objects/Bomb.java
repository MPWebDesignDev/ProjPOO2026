package objects;

import pt.iscte.poo.utils.Direction;
import pt.iscte.poo.utils.Point2D;

public class Bomb extends MovableObject{

    private int ticksToDetonate;
    private boolean exploded = false;
    private boolean fuseLit = false;

    public Bomb(String name, Point2D point2D) {
        super(name, point2D);
    }

    //Start: Bomb processor
    public boolean tickExplode(){//Allows for ticks to be counted down as the timer goes on, exploding after 10 ticks
        if(!fuseLit || exploded){
            return false;
        }

        ticksToDetonate--;
        if(ticksToDetonate == 0){
            exploded = true;
            return true;
        }
        return false;
    }
    public void igniteBomb() { //Called upon when user directly touches the bomb! (PlayerMove)
        if (!fuseLit && !exploded) {
            fuseLit = true;
            ticksToDetonate = 10;
        }
    }
    //End: Bomb processor

    @Override
    public boolean canMove(BoxRules rules) {
        return !exploded;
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
