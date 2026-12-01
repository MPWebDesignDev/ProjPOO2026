package objects;

import pt.iscte.poo.gui.ImageTile;
import pt.iscte.poo.utils.Direction;
import pt.iscte.poo.utils.Point2D;

public class Baba implements ImageTile {
    private Point2D position;
    private String direction = "r";
    private int movesNum = 0;

    public Baba(Point2D position) {
        this.position = position;
    }

    @Override
    public String getName() {
        return "baba-" + direction;
    }

    @Override
    public Point2D getPosition() {
        return position;
    }

    @Override
    public int getLayer() {
        return 25;
    }

    public void setPosition(Point2D position) {
        this.position = position;
    }

    public void setDirection(String direction) {
        this.direction = direction;
    }


    public void turn(Direction d) {
        if (d != null) {
            this.direction = d.name().substring(0, 1).toLowerCase();
        }
    }
    public int getMovesNum() {
        return movesNum;
    }

    public void move(Direction d) {
        if (d != null) {
            turn(d);
            this.position = this.position.plus(d.asVector());
            movesNum++;
        }
    }
}
