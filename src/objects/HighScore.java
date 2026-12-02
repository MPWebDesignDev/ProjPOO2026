package objects;

import java.util.Comparator;

public class HighScore implements Comparable<HighScore> {
    public final String name;
    public final double seconds;
    public final int moves;

    public HighScore(String name, double seconds, int moves) {
        this.name = name;
        this.seconds = seconds;
        this.moves = moves;
    }


    @Override
    public int compareTo(HighScore o) {
        if (seconds < o.seconds) { //if the score is less than o it goes intfront of o
            return -1;
        }
        if (seconds > o.seconds) { //if the score is more than o it goes behind of o
            return 1;
        }
        if (moves < o.moves) { //Will analize only if seconds is == o.seconds
            return -1;
        }
        if (moves > o.moves) {
            return 1;
        }
        return 0;
    }

    public String toString (){ //Converts information into a string to be placed into the document
        return name + ";" + seconds + ";" + moves;
    }

    public static HighScore fromLine(String line){
        String[] parts = line.split(";"); //Splits line generated into 3 parts
        if(parts.length < 3){
            return null;
        }
        return new HighScore(parts[0], Double.parseDouble(parts[1]), Integer.parseInt(parts[2]));
    }
}
