package objects;

import pt.iscte.poo.utils.Direction;
import pt.iscte.poo.utils.Point2D;

public class Ghost extends MovableObject {

    private String direction = "r";

    public Ghost(String name, Point2D position) {
        super(name, position);
    }

    @Override
    public String getName() {
        return "ghost-" + direction;
    }

    @Override
    public boolean canMove(BoxRules rules) {
        return true;
    }

    public void turn(Direction d) {
        if (d != null) {
            this.direction = d.name().substring(0, 1).toLowerCase();
        }
    }
}