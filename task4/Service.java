
import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.util.LinkedHashMap;
import java.util.Map;

public class Service extends UnicastRemoteObject
    implements TreasureInterface {

    private static final int SIZE = 8;
    private static final int MAX_EXPLORERS = 4;
    private static final int MAX_ENERGY = 20;
    private static final int TIMEOUT = 90000;

    private char world[][] = new char[SIZE][SIZE];
    private char sharedMap[][] = new char[SIZE][SIZE];

    private int treasuresRemaining = 5;
    private int nextId = 1;
    private boolean missionComplete = false;

    private Map<String, Explorer> explorers = new LinkedHashMap<>();

    // Explorer information
    private static class Explorer {

        String id;
        String name;

        int row;
        int col;

        int energy = 20;
        int score = 0;
        int treasures = 0;

        boolean active = true;

        long lastSeen = System.currentTimeMillis();

        char knownMap[][] = new char[SIZE][SIZE];

        Explorer(String id, String name, int row, int col) {

            this.id = id;
            this.name = name;
            this.row = row;
            this.col = col;

            for (int i = 0; i < SIZE; i++) {
                for (int j = 0; j < SIZE; j++) {
                    knownMap[i][j] = '?';
                }
            }
        }
    }

    // Constructor
    public Service() throws RemoteException {

        super(2000);

        // Initialize grid
        for (int i = 0; i < SIZE; i++) {
            for (int j = 0; j < SIZE; j++) {

                world[i][j] = '.';
                sharedMap[i][j] = '?';
            }
        }

        // Place treasures
        world[1][1] = '$';
        world[1][6] = '$';
        world[2][4] = '$';
        world[4][2] = '$';
        world[5][5] = '$';

        // Place obstacles
        world[0][3] = '#';
        world[1][3] = '#';
        world[2][2] = '#';
        world[2][6] = '#';
        world[3][3] = '#';
        world[3][5] = '#';
        world[4][4] = '#';
        world[5][1] = '#';
        world[6][2] = '#';
        world[6][4] = '#';

        // Place traps
        world[1][5] = '!';
        world[3][1] = '!';
        world[5][3] = '!';
    }

    // Register explorer
    public synchronized String registerExplorer(String name) {

        cleanupInactive();

        if (name == null || name.trim().isEmpty()) {
            return "ERROR: Enter a valid name";
        }

        if (activeCount() >= MAX_EXPLORERS) {
            return "ERROR: Maximum explorers reached";
        }

        // Four starting positions
        int starts[][] = {
                { 0, 0 },
                { 0, 7 },
                { 7, 0 },
                { 7, 7 }
        };

        // Find a free starting position
        for (int i = 0; i < starts.length; i++) {

            int r = starts[i][0];
            int c = starts[i][1];

            if (!isOccupied(r, c, null)) {

                String id = "E" + nextId++;

                Explorer e = new Explorer(
                        id, name.trim(), r, c);

                explorers.put(id, e);

                // Discover nearby cells
                revealAround(e);

                System.out.println(
                        name + " joined as " + id);

                // Return ID and starting position
                return id + "|" + (r + 1) + "|" + (c + 1);
            }
        }

        return "ERROR: No free starting position";
    }

    // Check whether another explorer occupies a cell
    private boolean isOccupied(
            int row, int col, String exceptId) {

        for (Explorer e : explorers.values()) {

            if (e.active &&
                    (exceptId == null || !e.id.equals(exceptId)) &&
                    e.row == row && e.col == col) {

                return true;
            }
        }

        return false;
    }

    // Count active explorers
    private int activeCount() {

        int count = 0;

        for (Explorer e : explorers.values()) {
            if (e.active) {
                count++;
            }
        }

        return count;
    }

    // Remove explorers that stop sending requests
    private void cleanupInactive() {

        long now = System.currentTimeMillis();

        for (Explorer e : explorers.values()) {

            if (e.active &&
                    now - e.lastSeen > TIMEOUT) {

                e.active = false;

                System.out.println(
                        e.name + " disconnected. Position released.");
            }
        }
    }

    // Find active explorer and update heartbeat
    private Explorer getExplorer(String id) {

        cleanupInactive();

        Explorer e = explorers.get(id);

        if (e == null || !e.active) {
            return null;
        }

        e.lastSeen = System.currentTimeMillis();

        return e;
    }

    // Discover nearby cells
    private void revealAround(Explorer e) {

        for (int r = e.row - 1; r <= e.row + 1; r++) {

            for (int c = e.col - 1; c <= e.col + 1; c++) {

                if (r >= 0 && r < SIZE &&
                        c >= 0 && c < SIZE) {

                    e.knownMap[r][c] = world[r][c];
                }
            }
        }
    }

    // Update a changed cell for everyone
    private void updateCellForEveryone(
            int row, int col, char value) {

        world[row][col] = value;
        sharedMap[row][col] = value;

        for (Explorer e : explorers.values()) {

            e.knownMap[row][col] = value;
        }
    }

    // Move explorer
    public synchronized String move(
            String id, String direction) {

        Explorer e = getExplorer(id);

        if (e == null) {
            return "ERROR: Explorer is inactive. Join again.";
        }

        if (missionComplete) {
            return "Mission already completed!";
        }

        if (e.energy <= 0) {
            return "No energy! Use REST to recover.";
        }

        if (direction == null) {
            return "Invalid direction!";
        }

        direction = direction.trim().toUpperCase();

        int dr = 0;
        int dc = 0;

        // Movement directions
        switch (direction) {

            case "N":
            case "NORTH":
                dr = -1;
                break;

            case "S":
            case "SOUTH":
                dr = 1;
                break;

            case "E":
            case "EAST":
                dc = 1;
                break;

            case "W":
            case "WEST":
                dc = -1;
                break;

            default:
                return "Invalid direction!";
        }

        int newRow = e.row + dr;
        int newCol = e.col + dc;

        // Check grid boundary
        if (newRow < 0 || newRow >= SIZE ||
                newCol < 0 || newCol >= SIZE) {

            return "Cannot move outside the grid!";
        }

        // Check obstacle
        if (world[newRow][newCol] == '#') {

            e.knownMap[newRow][newCol] = '#';

            return "Obstacle ahead! Choose another direction.";
        }

        // Check other explorer
        if (isOccupied(newRow, newCol, id)) {

            return "Another explorer occupies this cell!";
        }

        // Move explorer
        e.row = newRow;
        e.col = newCol;

        // Moving costs one energy
        e.energy--;

        String result = "Movement successful!";

        char cell = world[newRow][newCol];

        // Check trap
        if (cell == '!') {

            e.energy = Math.max(0, e.energy - 4);

            // Trap is triggered and removed
            updateCellForEveryone(
                    newRow, newCol, '.');

            result = "Trap triggered! Lost 4 additional energy.";
        }

        // Check treasure
        else if (cell == '$') {

            e.score += 10;
            e.treasures++;

            e.energy = Math.min(
                    MAX_ENERGY, e.energy + 5);

            treasuresRemaining--;

            // Remove collected treasure globally
            updateCellForEveryone(
                    newRow, newCol, '.');

            result = "TREASURE FOUND! +10 points and +5 energy!";
        }

        // Reveal nearby cells
        revealAround(e);

        // Check mission completion
        if (treasuresRemaining == 0) {

            missionComplete = true;

            result += "\nMISSION COMPLETED! All treasures collected!";
        }

        result += "\nPosition: (" +
                (e.row + 1) + "," + (e.col + 1) + ")";

        result += "\nEnergy: " + e.energy;

        result += "\nScore: " + e.score;

        return result;
    }

    // Restore energy
    public synchronized String rest(String id) {

        Explorer e = getExplorer(id);

        if (e == null) {
            return "ERROR: Explorer is inactive";
        }

        if (e.energy == MAX_ENERGY) {
            return "Energy is already full!";
        }

        e.energy = Math.min(MAX_ENERGY, e.energy + 5);

        return "Rest completed! Current energy: " + e.energy;
    }

    // Share discoveries with all explorers
    public synchronized String shareDiscoveries(String id) {

        Explorer e = getExplorer(id);

        if (e == null) {
            return "ERROR: Explorer is inactive";
        }

        int count = 0;

        for (int r = 0; r < SIZE; r++) {

            for (int c = 0; c < SIZE; c++) {

                if (e.knownMap[r][c] != '?' &&
                        sharedMap[r][c] != e.knownMap[r][c]) {

                    sharedMap[r][c] = e.knownMap[r][c];

                    count++;
                }
            }
        }

        return "Shared " + count +
                " discovered cells with all explorers!";
    }

    // Display map
    public synchronized String getMap(String id) {

        Explorer e = getExplorer(id);

        if (e == null) {
            return "ERROR: Explorer is inactive";
        }

        char display[][] = new char[SIZE][SIZE];

        // Combine personal and shared discoveries
        for (int r = 0; r < SIZE; r++) {

            for (int c = 0; c < SIZE; c++) {

                if (e.knownMap[r][c] != '?') {
                    display[r][c] = e.knownMap[r][c];
                } else {
                    display[r][c] = sharedMap[r][c];
                }
            }
        }

        // Show positions of active explorers
        for (Explorer other : explorers.values()) {

            if (other.active) {

                if (other.id.equals(id)) {
                    display[other.row][other.col] = '@';
                } else {
                    display[other.row][other.col] = other.id.charAt(1);
                }
            }
        }

        String result = "\nTREASURE HUNT MAP\n";

        result += "   1 2 3 4 5 6 7 8\n";

        for (int r = 0; r < SIZE; r++) {

            result += (r + 1) + "  ";

            for (int c = 0; c < SIZE; c++) {

                result += display[r][c] + " ";
            }

            result += "\n";
        }

        result += "\n@ = You, 1-4 = Other explorers";
        result += "\n? = Unknown, . = Empty";
        result += "\n$ = Treasure, # = Obstacle, ! = Trap";

        return result;
    }

    // Get explorer and mission status
    public synchronized String getStatus(String id) {

        Explorer e = getExplorer(id);

        if (e == null) {
            return "ERROR: Explorer is inactive";
        }

        String result = "\nEXPLORER STATUS\n";

        result += "Name: " + e.name + "\n";
        result += "ID: " + e.id + "\n";

        result += "Position: (" +
                (e.row + 1) + "," +
                (e.col + 1) + ")\n";

        result += "Energy: " + e.energy + "/" +
                MAX_ENERGY + "\n";

        result += "Score: " + e.score + "\n";

        result += "Treasures collected: " +
                e.treasures + "\n";

        result += "Total treasures remaining: " +
                treasuresRemaining + "\n";

        result += "Active explorers: " +
                activeCount() + "\n";

        result += "Mission: " +
                (missionComplete ? "COMPLETED" : "IN_PROGRESS");

        return result;
    }

    // Explorer leaves the mission
    public synchronized String leave(String id) {

        Explorer e = getExplorer(id);

        if (e == null) {
            return "Explorer is already inactive.";
        }

        e.active = false;

        return e.name + " left the mission. Position released.";
    }
}
