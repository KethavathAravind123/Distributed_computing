
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.util.Scanner;

public class client1 {

    public static void main(String[] args) {

        try {
            Registry registry =
                    LocateRegistry.getRegistry("localhost", 1099);

            GameService service =
                    (GameService) registry.lookup("TicTacToeService");

            Scanner scanner = new Scanner(System.in);

            String response = service.registerPlayer();

            System.out.println(response);

            if (!response.startsWith("REGISTERED")) {
                return;
            }

            String playerId = response.substring(
                    response.indexOf("ID: ") + 4
            ).trim();

            char symbol = response.contains("Player X") ? 'X' : 'O';

            System.out.println("You are Player " + symbol);

            while (true) {

                String state = service.getGameState();

                System.out.println("\n" + state);

                if (state.contains("PLAYER_X_WON")
                        || state.contains("PLAYER_O_WON")
                        || state.contains("GAME STATUS: DRAW")) {

                    System.out.println("Game Over!");
                    break;
                }

                if (!state.contains("CURRENT TURN: " + symbol)) {
                    Thread.sleep(1000);
                    continue;
                }

                System.out.println("Your turn!");

                System.out.print("Enter row (1-3): ");
                int row = scanner.nextInt();

                System.out.print("Enter column (1-3): ");
                int col = scanner.nextInt();

                String result = service.makeMove(
                        playerId,
                        row - 1,
                        col - 1
                );

                System.out.println(result);
            }

        } catch (Exception e) {
            System.out.println("Client 1 Error: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
