package objects;

import pt.iscte.poo.utils.Point2D;

public class Ghost extends MovableObject{


    public Ghost(String name, Point2D position) {
        super(name, position);
    }
    @Override
    public String getName() {
        return "ghost";
    }

    @Override
    public boolean canMove(BoxRules rules) {
        return true;
    }
}
