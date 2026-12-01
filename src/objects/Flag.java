package objects;

import pt.iscte.poo.utils.Point2D;

public class Flag extends MovableObject{

    public Flag(String name, Point2D position) {
        super(name, position);
    }

    @Override
    public String getName() {
        return "flag";
    }


    @Override
    public boolean canMove(BoxRules rules) {
        return false;
    }
}
