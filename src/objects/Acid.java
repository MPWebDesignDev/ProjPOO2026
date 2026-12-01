package objects;

import pt.iscte.poo.utils.Point2D;

public class Acid extends MovableObject{


    public Acid(String name, Point2D position) {
        super(name, position);
    }

    @Override
    public String getName() {
        return "acid";
    }

    @Override
    public boolean canMove(BoxRules rules) {
        return true;
    }


}
