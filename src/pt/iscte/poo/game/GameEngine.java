package pt.iscte.poo.game;

import java.awt.event.KeyEvent;
import java.io.File;

import objects.Baba;
import pt.iscte.poo.gui.ImageGUI;
import pt.iscte.poo.observer.Observed;
import pt.iscte.poo.observer.Observer;
import pt.iscte.poo.utils.Direction;

public class GameEngine implements Observer {

    private static GameEngine INSTANCE = new GameEngine();
    private static final String ROOMS_DIRECTORY = "rooms";
    private int level = 0;

    private Room currentRoom;
    private int lastTickProcessed = 0;
    private File currentRoomFile;

    private static final int FINAL_LEVEL = 2; //Needs to be changed dependent on number of levels
    private int totalTicks = 0;
    private int totalMoves = 0;
    private boolean finished = false;

    //Start: Level Processor
    public void nextLevel() {
        if (finished){
            return;
        }

        if(getPlayer() != null){
            totalMoves += getPlayer().getMovesNum();
        }
        int currentTotalTicks = ImageGUI.getInstance().getTicks();

        if(currentTotalTicks > lastTickProcessed){
            totalTicks += currentTotalTicks - lastTickProcessed;
            lastTickProcessed = currentTotalTicks;
        }
        if(level >= FINAL_LEVEL){
            finished = true;
            int totalTicks = lastTickProcessed;
            String name = ImageGUI.getInstance().askUser( "Name: ");

            Room.recordAndShowHSTable(name, totalTicks, totalMoves);
            return;
        }

        level++;
        loadRoomFile();
        File nextFile = new File(ROOMS_DIRECTORY + "/room" + level + ".txt");
        if (nextFile.exists()) {
            currentRoom = Room.readRoom(nextFile); //Updates current room to next level
            updateGUI();
        }
    }
    public void loadRoomFile() {
        currentRoomFile = new File(ROOMS_DIRECTORY + "/room" + level + ".txt"); //Gets file
        currentRoom = Room.readRoom(currentRoomFile); //Makes current room be "the current room"
        updateGUI();
    }
    public void restartLevel() {
        loadRoomFile();
    }
    //End: Level Processor


    private GameEngine() {
        loadRoomFile();
    }

	public static GameEngine getInstance() {
		return INSTANCE;
	}

    @Override
    public void update(Observed source) {

        if (ImageGUI.getInstance().wasKeyPressed()) {


            int k = ImageGUI.getInstance().keyPressed();

            if (k == KeyEvent.VK_R) {
                restartLevel();
                return;
            }

            if (k == KeyEvent.VK_LEFT || k == KeyEvent.VK_RIGHT || k == KeyEvent.VK_UP || k == KeyEvent.VK_DOWN) {
                Direction d = Direction.directionFor(k);

                currentRoom.playerMove(d);
                updateGUI();
            }
        }


        int t = ImageGUI.getInstance().getTicks();
        while (lastTickProcessed < t) {
            processTick();
        }
        ImageGUI.getInstance().update();
    }

    private void processTick() {
        lastTickProcessed++;
        if (currentRoom != null) {
            currentRoom.tickTreater();
            updateGUI();
        }
    }
    public void updateGUI() {
        if (currentRoom != null) {
            ImageGUI.getInstance().clearImages();

            ImageGUI.getInstance().addImages(currentRoom.getObjects());
            String levelName = (currentRoomFile != null) ? currentRoomFile.getName() : ("room" + level + ".txt");
            ImageGUI.getInstance().setStatusMessage("Level: " + currentRoomFile.getName() + " | Moves: " + getPlayer().getMovesNum() + " | Restart: R | Total Time: " + lastTickProcessed);
        }
    }


    public Baba getPlayer() {
        return currentRoom.getPlayer();
    }


}
