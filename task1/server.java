
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;

public class server {

    public static void main(String[] args) {

        try {

            ServiceImpl service = new ServiceImpl();

            Registry registry = LocateRegistry.createRegistry(1099);

            registry.rebind("TicTacToeService", service);

            System.out.println("Tic-Tac-Toe RMI Server Started!");
            System.out.println("Waiting for players...");
            System.out.println("Server running on port 1099.");

        } catch (Exception e) {

            System.out.println("Server Error: " + e.getMessage());
            e.printStackTrace();

        }
    }
}
