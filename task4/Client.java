
import java.rmi.registry.LocateRegistry;
import java.rmi.Remote;
import java.rmi.RemoteException;
import java.rmi.registry.Registry;
import java.util.Scanner;
import java.util.concurrent.atomic.AtomicBoolean;

public class Client {

    public static void main(String[] args) {

        if (args.length < 1) {

            System.out.println(
                    "Usage: java Client <Server-IP>");

            return;
        }

        try {

            String serverIP = args[0];

            // Connect to server
            Registry registry = LocateRegistry.getRegistry(serverIP, 1099);

            // Get remote game object
            TreasureInterface game = (TreasureInterface) registry.lookup("TreasureHunt");

            Scanner sc = new Scanner(System.in);

            // Register explorer
            System.out.print("Enter explorer name: ");

            String name = sc.nextLine();

            String registration = game.registerExplorer(name);

            if (registration.startsWith("ERROR")) {

                System.out.println(registration);
                return;
            }

            // Read explorer ID and position
            String parts[] = registration.split("\\|");

            String id = parts[0];

            System.out.println("\nWelcome to Treasure Hunt!");

            System.out.println("Your Explorer ID: " + id);

            System.out.println(
                    "Starting Position: (" +
                            parts[1] + "," + parts[2] + ")");

            // Heartbeat thread
            AtomicBoolean running = new AtomicBoolean(true);

            Thread heartbeat = new Thread(() -> {

                while (running.get()) {

                    try {

                        game.getStatus(id);

                        Thread.sleep(10000);

                    } catch (Exception ex) {

                        if (running.get()) {
                            System.out.println(
                                    "\nConnection to server lost!");
                        }

                        break;
                    }
                }
            });

            heartbeat.setDaemon(true);
            heartbeat.start();

            // Show initial information
            System.out.println(game.getMap(id));

            System.out.println(game.getStatus(id));

            System.out.println("\nCOMMANDS:");
            System.out.println("N / NORTH   - Move North");
            System.out.println("S / SOUTH   - Move South");
            System.out.println("E / EAST    - Move East");
            System.out.println("W / WEST    - Move West");
            System.out.println("REST        - Recover energy");
            System.out.println("SHARE       - Share discoveries");
            System.out.println("MAP         - View map");
            System.out.println("STATUS      - View status");
            System.out.println("HELP        - Show commands");
            System.out.println("QUIT        - Leave mission");

            // Main game loop
            while (true) {

                System.out.print("\nEnter command: ");

                String command = sc.nextLine().trim().toUpperCase();

                if (command.isEmpty()) {
                    continue;
                }

                if (command.equals("QUIT") ||
                        command.equals("EXIT")) {

                    System.out.println(game.leave(id));
                    break;
                }

                else if (command.equals("MAP")) {

                    System.out.println(game.getMap(id));
                }

                else if (command.equals("STATUS")) {

                    System.out.println(game.getStatus(id));
                }

                else if (command.equals("SHARE")) {

                    System.out.println(
                            game.shareDiscoveries(id));

                }

                else if (command.equals("REST")) {

                    System.out.println(game.rest(id));

                    System.out.println(game.getStatus(id));
                }

                else if (command.equals("HELP")) {

                    System.out.println(
                            "Use N, S, E, W, REST, SHARE, MAP, STATUS or QUIT.");
                }

                else {

                    String direction = command;

                    // Support MOVE NORTH, MOVE SOUTH, etc.
                    if (command.startsWith("MOVE ")) {

                        direction = command.substring(5).trim();
                    }

                    if (direction.equals("UP")) {
                        direction = "N";
                    }

                    if (direction.equals("DOWN")) {
                        direction = "S";
                    }

                    if (direction.equals("RIGHT")) {
                        direction = "E";
                    }

                    if (direction.equals("LEFT")) {
                        direction = "W";
                    }

                    // Send movement request to server
                    if (direction.equals("N") ||
                            direction.equals("S") ||
                            direction.equals("E") ||
                            direction.equals("W") ||
                            direction.equals("NORTH") ||
                            direction.equals("SOUTH") ||
                            direction.equals("EAST") ||
                            direction.equals("WEST")) {

                        System.out.println(
                                game.move(id, direction));

                        System.out.println(game.getMap(id));

                        System.out.println(game.getStatus(id));

                    } else {

                        System.out.println(
                                "Invalid command! Type HELP.");
                    }
                }
            }

            // Stop heartbeat
            running.set(false);
            heartbeat.interrupt();

            sc.close();

            System.out.println("Explorer disconnected.");

        } catch (Exception e) {

            System.out.println("Client Error: " + e);
            e.printStackTrace();
        }
    }
}

interface TreasureInterface extends Remote {
    String registerExplorer(String name) throws RemoteException;
    String getStatus(String id) throws RemoteException;
    String getMap(String id) throws RemoteException;
    String leave(String id) throws RemoteException;
    String shareDiscoveries(String id) throws RemoteException;
    String rest(String id) throws RemoteException;
    String move(String id, String direction) throws RemoteException;
}
