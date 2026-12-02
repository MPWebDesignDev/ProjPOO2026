package pt.iscte.poo.game;

import java.awt.*;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Scanner;
import objects.*;
import objects.Box;
import pt.iscte.poo.gui.ImageGUI;
import pt.iscte.poo.gui.ImageTile;
import pt.iscte.poo.utils.Direction;
import pt.iscte.poo.utils.Point2D;

import javax.swing.*;


public class Room {

    private List<ImageTile> objects;
    private String roomName;
    private Baba player;
    private int cols;
    private int rows;

    public Room() {
        objects = new ArrayList<>();
    }

    private boolean inBounds(Point2D pos) {
        if (pos == null) {
            return false;
        }
        return pos.getX() >= 0 || pos.getX() < cols || pos.getY() >= 0 || pos.getY() < rows;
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

    //Start: Movement of Player and determining what is around
    private ImageTile objectAt(Point2D pos) { //Auxiliar function (playerMove & more) for movements to see what is where when baba or ghost move tile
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
    public void playerMove(Direction d) {
        if (player == null || d == null || !inBounds(player.getPosition())) {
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

        if(target instanceof Flag || (hasBoxAt(newPosition) && rule == BoxRules.WIN)){ //Allows game progression to next level
            GameEngine.getInstance().nextLevel();
            ImageGUI.getInstance().showMessage("YOU PASSED THIS LEVEL", "you passd this level");
            return;
        }


        if (target instanceof Pushable) {
            if (!push(newPosition, d, rule)) {
                if (target instanceof WordObject) {
                    return;
                }
            }
            if (target instanceof Bomb) {
                ((Bomb) target).igniteBomb();
            }
        }
        player.move(d);

        Point2D pos = player.getPosition();
        if (hasHoleAt(pos) && !hasBoxAt(pos)) {
            GameEngine.getInstance().restartLevel();
            ImageGUI.getInstance().showMessage("YOU DIED", "Baba fell in a hole");
            return;
        }

        removeObjectsInHoles();

        if (target instanceof Flag) {
            GameEngine.getInstance().nextLevel();
            return;
        }
        if (target instanceof Acid) {
            GameEngine.getInstance().restartLevel();
            return;
        }

        ghostMove(d);
    }
    private boolean hasHoleAt(Point2D pos){ //Auxiliar function (playerMove & more) for movements to see what is where when baba
        for (ImageTile obj : objects) {
            if (obj instanceof Hole && obj.getPosition().equals(pos)) { //if in exact position it's a hole
                return true;
            }
        }
        return false;
    }
    private boolean hasBoxAt(Point2D pos) { //Auxiliar function (playerMove & more) for movements to see what is where when baba
        for (ImageTile obj : objects) {
            if (obj instanceof Box && obj.getPosition().equals(pos)) {
                return true;
            }
        }
        return false;
    }
    private boolean push(Point2D start, Direction d, BoxRules rule) { //Allows for two or more objects to be pushed at once
        List<Pushable> list = new ArrayList<>(); //Array that sees objects that are movable and "stacks them"
        Point2D pos = start;

        while (inBounds(pos)) {
            ImageTile obj = objectAt(pos);
            if (obj instanceof Wall || (obj instanceof Box && rule == BoxRules.STOP)) {
                return false;
            }
            if (!(obj instanceof Pushable)) {
                break;
            }

            Pushable p = (Pushable) obj;
            if (!p.canMove(rule)) { //if due to rule implemented the object cannot be pushed
                return false;
            }
            list.add(p); //Adds pushable object to the array list
            pos = pos.plus(d.asVector()); //Position is updated upon move
        }

        if (list.isEmpty()) {
            return false;
        }

        Pushable last = list.get(list.size() - 1);

        boolean acidOnRock = (last instanceof Acid) && hasRockAt(pos);

        if (!acidOnRock && !nextIsEmpty(pos, rule)) {
            return false;
        }

        for (int i = list.size() - 1; i >= 0; i--) {
            Pushable p = list.get(i);
            if (p.move(d) && p instanceof ImageTile) {
                Point2D currentPos = ((ImageTile) p).getPosition();
                rockMelter(currentPos);
                removeObjectsInHoles();
            }
        }

        return true;
    }
    public boolean nextIsEmpty(Point2D position, BoxRules rule) {
        if (!inBounds(position)) {
            return false;
        }

        for (ImageTile obj : objects) {
            if (position.equals(obj.getPosition())) {
                if (obj instanceof Dirt || obj instanceof Grass) {
                    continue;
                }
                if (obj instanceof Wall) {
                    return false;
                }
                if (obj instanceof Box && rule == BoxRules.STOP) { //Only blocks if rule is stop
                    return false;
                }
                if (obj instanceof Pushable && !(obj instanceof Box)) {
                    return false;
                }
            }
        }
        return true;
    }
    //End: Movement of Player and determining what is around



    //Start: Ghost and all of its movements acts similarly to Baba
    public void ghostMove(Direction playerDirection){


        Direction ghostDirection = playerDirection.opposite();
        BoxRules rule = BoxRules.fromRoom(objects);

        List<Ghost> ghosts =new ArrayList<>(); //Ghost adder
        for(ImageTile obj : objects){
            if(obj instanceof Ghost){
                ghosts.add((Ghost) obj);
            }
        }

        for(Ghost ghost : ghosts){ //Percorre os ghosts

            if(playerDirection == null || !inBounds(ghost.getPosition())){
                return;
            }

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
                if (!push(nextPos, ghostDirection, rule)) {
                    continue;
                }
            }
            ghost.turn(ghostDirection);
            ghost.move(ghostDirection);
            rockMelter(ghost.getPosition());
            removeObjectsInHoles();


            if(objectAt(ghost.getPosition()) instanceof Hole){
                objects.remove(ghost);
                continue;
            }

            if(player != null && (ghost.getPosition().equals(player.getPosition()) || objectAt(ghost.getPosition()) instanceof Flag)){
                GameEngine.getInstance().restartLevel(); //Process's if Baba touches the ghost
            }
        }

    }
    //End: Ghost and all of its movements acts similarly to Baba


    //Start: Acid processing rock and eliminating it
    private boolean hasRockAt(Point2D pos) {
        for (ImageTile obj : objects) {
            if (obj instanceof Rock && obj.getPosition().equals(pos)) {
                return true;
            }
        }
        return false;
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
    //End:Acid processing rock and eliminating it



    //Start: Hole Processing
    private void removeObjectsInHoles() { //Auxiliar function that allows any object to be removed if they go in the ghole
        List<ImageTile> toRemove = new ArrayList<>();//Creates an array list with objects to dissapear

        for (ImageTile obj : objects) {
            if (obj instanceof Dirt || obj instanceof Grass || obj instanceof Hole || obj instanceof Box || obj == player) {
                continue;
            }
            if (hasHoleAt(obj.getPosition())) { //Adds object to hole remover array
                toRemove.add(obj);
            }
        }

        objects.removeAll(toRemove); //Removes all objects in array
    }
    //End: Hole Processing

    //Start: Bomb treater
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
                if (!inBounds(adjacent)) {
                    continue;
                }

                for (ImageTile obj : objects) {
                    if (!obj.getPosition().equals(adjacent)) {
                        continue;
                    }
                    if (obj instanceof Dirt) {
                        continue;
                    }
                    if (obj == player) {
                        GameEngine.getInstance().restartLevel();
                    }
                    if (obj instanceof Wall) {
                        toExplode.add(obj);
                        wallChanger.add(new CrackedWall("Cracked Wall", adjacent));
                    } else {
                        toExplode.add(obj);
                    }
                }
            }
        }
        objects.removeAll(toExplode);
        objects.addAll(wallChanger);
    }
    //Start: Bomb treater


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


    public static void recordAndShowHSTable(String name, double seconds, int moves){
        File file = new File("Highscores.txt"); //Creates new HS file
        List<HighScore> listGen = new ArrayList<>();

        //Start: if highscore.txt exists it'll convert each existing line into a HighScore

        if(file.exists()){
            try (Scanner scanner = new Scanner(file)){
                while(scanner.hasNextLine()){
                    HighScore hs = HighScore.fromLine(scanner.nextLine());
                    if(hs != null){
                        listGen.add(hs);
                    }
                }
            } catch (FileNotFoundException e) {
                throw new RuntimeException(e);
            }
        }
        //End: if highscore.txt exists it'll convert each existing line into a HighScore

        //Start: Adding players highest score from best to worst only keeping the top 10
        listGen.add(new HighScore(name, seconds, moves));
        Collections.sort(listGen);
        while (listGen.size() > 10){
            listGen.remove(listGen.size() - 1);
        }
        //End: Adding players highest score from best to worst only keeping the top 10

        // Start: Overwriting highscores.txt with the updated Top 10 list
        try(PrintWriter printWriter = new PrintWriter(file)) {
            for(HighScore hs : listGen){
                printWriter.println(hs.toString());
            }

        }
        catch (FileNotFoundException e) {
            throw new RuntimeException(e);
        }

        //Start: Creating message to show up after the game is finished!
        String text = "TOP 10 HIGHSCORES\n";
        for (int i = 0; i < listGen.size(); i++) {
            HighScore hs = listGen.get(i);
            text = text + (i + 1) + ". " + hs.name + " | " + String.format("%.2fs", hs.seconds) + " | " + hs.moves + " moves\n";
        }
        ImageGUI.getInstance().showMessage("Highscores", text);
        ImageGUI.getInstance().dispose();
        System.exit(0);
        //End: Creating message to show up after the game is finished!
    }


    public Baba getPlayer() {
        return player;
    }
}