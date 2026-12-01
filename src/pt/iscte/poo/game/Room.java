package pt.iscte.poo.game;

import java.awt.*;
import java.io.File;
import java.io.FileNotFoundException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Scanner;
import objects.WordObject;
import objects.*;
import objects.Box;
import pt.iscte.poo.gui.ImageTile;
import pt.iscte.poo.utils.Direction;
import pt.iscte.poo.utils.Point2D;

import javax.swing.*;

import static java.nio.file.Files.move;

public class Room {

    private List<ImageTile> objects;
    private String roomName;
    private Baba player;
    private int cols;
    private int rows;

    public Room() {
        objects = new ArrayList<>();
    }

    private void setName(String name) {
        roomName = name;
    }

    public String getName() {
        return roomName;
    }

    public void addObject(ImageTile obj) {
        objects.add(obj);
    }

    public List<ImageTile> getObjects() {
        return objects;
    }

    public void playerMove(Direction d) {
        if (player == null || d == null) {
            return;
        }

        player.turn(d);

        Point2D newPosition = player.getPosition().plus(d.asVector());
        if (!inBounds(newPosition)) {
            return;
        }

        BoxRules rule = BoxRules.fromRoom(objects);
        ImageTile target = objectAt(newPosition);

        // Block entry on walls, STOP boxes, or unmovable/word tiles when blocked or in a corner
        if (target instanceof Wall || (target instanceof Box && rule == BoxRules.STOP)) {
            return;
        }

        if(target instanceof Flag || target instanceof Box && rule == BoxRules.WIN){ //Allows game progression to next level
            GameEngine.getInstance().nextLevel();
            return;
        }

        if (target instanceof Pushable) {
            Pushable pushable = (Pushable) target;
            if (!pushable.canMove(rule)) {
                if (target instanceof WordObject) {
                    return;
                }
            } else {
                Point2D beyondPos = newPosition.plus(d.asVector());
                if (!nextIsEmpty(beyondPos, rule)) {
                    return;
                }
                pushable.move(d);
                if (target instanceof Bomb) {
                    ((Bomb) target).igniteBomb();
                }
            }
        }
        player.move(d);
        if (objectAt(player.getPosition()) instanceof Flag) {
            GameEngine.getInstance().nextLevel();
        }
        else if(objectAt(player.getPosition()) instanceof Bomb){
            objects.remove(player);
            player = null;
        }
        ghostMove(d);
    }

    public void ghostMove(Direction playerDirection){
        if(playerDirection == null){
            return;
        }

        Direction ghostDirection = playerDirection.opposite();
        BoxRules rule = BoxRules.fromRoom(objects);

        List<Ghost> ghosts =new ArrayList<>();
        for(ImageTile obj : objects){
            if(obj instanceof Ghost){
                ghosts.add((Ghost) obj);
            }
        }

        for(Ghost ghost : ghosts){
            if(!objects.contains(ghost)){
                continue;
            }

            Point2D nextPos = ghost.getPosition().plus(ghostDirection.asVector());
            if(!inBounds(nextPos)){
                continue;
            }

            ImageTile target = objectAt(nextPos);

            if(target instanceof Box && rule ==BoxRules.STOP){
                continue;
            }

            if(target instanceof Pushable){
                Pushable pushable = (Pushable) target;
                if(!pushable.canMove(rule)){
                    continue;
                }
                Point2D beyondPos = nextPos.plus(ghostDirection.asVector());
                if(!nextIsEmptyGhost(beyondPos, rule)){
                    continue;
                }
                player.move(ghostDirection);
                rockMelter(beyondPos);
            }
            ghost.turn(ghostDirection);
            ghost.move(ghostDirection);

        if(objectAt(ghost.getPosition()) instanceof Hole){
            objects.remove(ghost);
            continue;
        }
        if(player != null && (ghost.getPosition().equals(player.getPosition()) || objectAt(ghost.getPosition()) instanceof Flag)){
            objects.remove(player);
            player = null;
        }
        }

    }

    private boolean nextIsEmptyGhost(Point2D pos, BoxRules rule) {
        if (!inBounds(pos)) return false;
        for (ImageTile obj : objects) {
            if (!obj.getPosition().equals(pos)) continue;
            if (obj instanceof Dirt || obj instanceof Grass || obj instanceof Ghost) continue;
            if (obj instanceof Wall || obj instanceof Pushable) return false;
            if (obj instanceof Box && (rule == BoxRules.STOP || rule == BoxRules.MOVE)) return false;
        }
        return true;
    }

    public boolean nextIsEmpty(Point2D position, BoxRules rule) {
        if (!inBounds(position)) {
            return false;
        }

        for (ImageTile obj : objects) {
            if (obj.getPosition().equals(position)) {
                if (obj instanceof Dirt || obj instanceof Grass) {
                    continue;
                }
                if (obj instanceof Wall || obj instanceof Pushable) {
                    return false;
                }
                if (obj instanceof Box && (rule == BoxRules.STOP || rule == BoxRules.MOVE)) {
                    return false;
                }
            }
        }
        return true;
    }

    private boolean inBounds(Point2D pos) {
        if (pos == null) {
            return false;
        }
        return pos.getX() >= 0 && pos.getX() < cols && pos.getY() >= 0 && pos.getY() < rows;
    }

    private ImageTile objectAt(Point2D pos) {
        for (ImageTile obj : objects) {
            if (!obj.getPosition().equals(pos)) {
                continue;
            }
            if (obj instanceof Dirt || obj instanceof Grass) {
                continue;
            }
            return obj;
        }
        return null;
    }

    public static Room readRoom(File f) {
        Room r = new Room();
        r.setName(f.getName());

        //Start 1: try-and-catch method to create basic ap generation based on text file
        try (Scanner sc = new Scanner(f)) {

            if (!sc.hasNextLine()) {
                return r;
            }

            //Start 2: reads first line to get map dimensions
            String mapDimension = sc.nextLine().trim();
            String[] parts = mapDimension.split(",");
            int cols = Integer.parseInt(parts[1].trim());
            int rows = Integer.parseInt(parts[0].trim());
            r.cols = cols;
            r.rows = rows;
            //End 2: reads first line to get map dimensions

            //Start 3: Fills Floor with dirt for the whole map dimensions
            for(int i = 0; i < rows; i++){
                for(int j = 0 ; j < cols; j++){
                    r.addObject(new Dirt(new Point2D(i,j)));
                }
            }
            //End 3: Fills Floor with dirt for the whole map dimensions

            //Start 4: Row reader that determines what object goes where dependent on what is written in map file
            int j = 0;
            while(j < rows && sc.hasNextLine()){

                String rawLine = sc.nextLine().replace("\r", "");
                String line = rawLine.trim();

                if(line.contains(",") || line.isEmpty()){
                    break;
                }

                //Start 5: Char checker to see and determine what is what
                for(int i = 0 ; i < line.length(); i++){
                    char c = line.charAt(i); //Checks char exactly at the point at which the for is in
                    Point2D position = new Point2D(i,j);

                    switch(c){
                        case 'X':
                            r.addObject(new Wall("Wall", position));
                            break;
                        case 'x':
                            r.addObject(new CrackedWall("Cracked Wall", position));
                            break;
                        case 'H':
                            r.addObject(new Hole("Hole", position));
                            break;
                        case 'g':
                            r.addObject(new Grass("Grass", position));
                            break;
                        case ' ':
                            //Since Dirt will already be occupying this space this is left empty
                            break;
                        case 'p':
                            r.addObject(new Peach("Peach", position));
                            break;
                        case 'G':
                            r.addObject(new Ghost("Ghost", position));
                            break;
                        case 'A':
                            r.addObject(new Acid("Acid", position));
                            break;
                        default:
                            throw new IllegalStateException("Unexpected value: " + c);
                    }
                }
                j++;
                //End 5: Char checker to see and determine what is what
            }
            //End 4: Row reader that determines what object goes where dependent on what is written in map file

            //Start 6: Line Reader that based on the "Objetos de Nível" will determine what exact location the object should be in on the map
            while(sc.hasNextLine()){

                String line = sc.nextLine().trim();
                if(line.isEmpty()){
                    continue; //The scanner continues as there is a space as shown in the example of a map file
                }

                String[] spacer = line.split(",");
                if(spacer.length>=3){ //Checks if format is correct <nomeDoObjeto>,<x>,<y>
                    String objName = spacer[0];
                    int xPosition = Integer.parseInt(spacer[1]);
                    int yPosition = Integer.parseInt(spacer[2]);
                    Point2D positon = new Point2D(xPosition,yPosition); //Tells the engine what exact location the object should be in on the map

                   //Start 7: objName checker to see what Java Class should be initialized and placed
                    switch (objName){
                        case "baba":
                            Baba baba = new Baba(positon);
                            r.player = baba;
                            r.addObject(baba);
                            break;
                        case "rock":
                            Rock rock = new Rock(objName,positon);
                            r.addObject(rock);
                            break;
                        case "bomb":
                            Bomb bomb = new Bomb(objName, positon);
                            r.addObject(bomb);
                            break;
                        case "box":
                            Box box = new Box(objName, positon);
                            r.addObject(box);
                            break;
                        case "flag":
                            Flag flag = new Flag(objName, positon);
                            r.addObject(flag);
                            break;
                        case "ghost":
                            Ghost ghost = new Ghost(objName, positon);
                            r.addObject(ghost);
                            break;
                        case "acid":
                            Acid acid = new Acid(objName, positon);
                            r.addObject(acid);
                            break;
                        case "wordBox":
                            WordBox wordBox = new WordBox(objName,positon);
                            r.addObject(wordBox);
                            break;
                        case "wordIs":
                            WordIs wordIs = new WordIs(objName,positon);
                            r.addObject(wordIs);
                            break;
                        case "wordWin":
                            WordWin wordWin = new WordWin(objName,positon);
                            r.addObject(wordWin);
                            break;
                        case "wordMove":
                            WordMove wordMove = new WordMove(objName,positon);
                            r.addObject(wordMove);
                            break;
                        case "wordStop":
                            WordStop wordStop = new WordStop(objName,positon);
                            r.addObject(wordStop);
                            break;

                        default:
                           throw new IllegalArgumentException(""); // If the object name doesn't match any known case it does nothing
                    }
                    //End 7: objName chacker to see what Java Class should be initialized and placed
                }

            }
        //End 6: Line Reader that based on the "Objetos de Nível" will determine what exact location the object should be in on the map
        }

        catch (FileNotFoundException e) {
           e.printStackTrace();
        }



        return r;
    }

    public void tickTreater(){ // Function that goes over all of the bombs on the map and takes care of acting out the explode function
        List<Bomb> bombsToTreat = new ArrayList<>();
        for(ImageTile obj : objects){
            if(obj instanceof Bomb){
                bombsToTreat.add((Bomb) obj);
            }
        }

        for(Bomb b : bombsToTreat){
            if(objects.contains(b) && b.tickExplode()){
                explodeBomb(b);
            }
        }
    }

    public void explodeBomb(Bomb bomb){
        Point2D bombPos = bomb.getPosition();
        List<ImageTile> toExplode = new ArrayList<>();
        List<CrackedWall> wallChanger = new ArrayList<>();

        toExplode.add(bomb);

        for(int i = -1; i <= 1; i++){
            for(int j = -1; j <= 1 ; j++){
                if(i == 0 && j == 0){ //Creates a 3x3 grid where it ignores the current position of the bomb
                    continue;
                }

                Point2D adjacent = new Point2D(bombPos.getX() + i , bombPos.getY() + j);
                if(!inBounds(adjacent)){
                    continue;
                }

                for(ImageTile obj : objects){
                    if(obj instanceof Dirt){
                        continue;
                    } if (obj instanceof Wall) {
                        toExplode.add((obj));
                        wallChanger.add(new CrackedWall("Cracked Wall" , adjacent));
                    }
                    else if( obj == player){
                        toExplode.add(obj);
                        player = null;
                    }
                    else {
                        toExplode.add(obj);
                    }
                }
            }
        }
        objects.removeAll(toExplode);
        objects.addAll(wallChanger);
    }


    private void rockMelter(Point2D pos){
        boolean hasAcid = false;
        boolean hasRock = false;

        for(ImageTile obj : objects){
            if(obj instanceof Acid){
                hasAcid = true;
            }
            if(obj instanceof Rock){
                hasRock = true;
            }
        }

        if (hasAcid && hasRock){
            List<ImageTile> rockRemover = new ArrayList<>();
            for(ImageTile obj : objects){
                if(obj.getPosition().equals(pos) && obj instanceof Rock){
                    rockRemover.add(obj);
                }
            }
            objects.removeAll(rockRemover);
        }
    }



    public Baba getPlayer() {
        return player;
    }
}