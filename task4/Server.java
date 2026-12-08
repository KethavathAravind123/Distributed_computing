
import java.rmi.Remote;
import java.rmi.RemoteException;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;

public class Server {

    // Remote interface
    public interface TreasureInterface extends Remote {

        String registerExplorer(String name)
                throws RemoteException;

        String move(String id, String direction)
                throws RemoteException;

        String rest(String id)
                throws RemoteException;

        String shareDiscoveries(String id)
                throws RemoteException;

        String getMap(String id)
                throws RemoteException;

        String getStatus(String id)
                throws RemoteException;

        String leave(String id)
                throws RemoteException;
    }

    public static void main(String[] args) {

        try {

            if (args.length < 1) {
                System.out.println(
                        "Usage: java Server <Server-IP>");
                return;
            }

            String serverIP = args[0];

            // Set server IP for RMI
            System.setProperty(
                    "java.rmi.server.hostname", serverIP);

            // Start RMI Registry
            Registry registry = LocateRegistry.createRegistry(1099);

            // Create Treasure Hunt service
            Service service = new Service();

            // Register service
            registry.rebind("TreasureHunt", service);

            System.out.println("Treasure Hunt Server Started!");
            System.out.println("Server IP: " + serverIP);
            System.out.println("Registry Port: 1099");
            System.out.println("Game Port: 2000");
            System.out.println("Waiting for explorers...");

        } catch (Exception e) {

            System.out.println("Server Error: " + e);
            e.printStackTrace();
        }
    }
}
