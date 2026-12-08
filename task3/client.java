
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.util.Scanner;

public class client {

    public static void main(String[] args) {

        try {

            Registry registry =
                    LocateRegistry.getRegistry("localhost", 1099);

            AggregationService service =
                    (AggregationService) registry.lookup("TreasureHunt");

            Scanner sc = new Scanner(System.in);

            System.out.println("=== Distributed Treasure Hunt ===");
            System.out.println("Find the hidden 6-digit code.");
            System.out.println("You have 10 attempts.");
            System.out.println("Enter unique digits only.");
            System.out.println();

            while (true) {

                String gameState = service.getGameState();

                if (gameState.contains("GAME STATUS: WON") ||
                    gameState.contains("GAME STATUS: LOST")) {

                    System.out.println(gameState);
                    break;
                }

                System.out.print("Enter your 6-digit guess: ");

                String guess = sc.nextLine().trim();

                if (!guess.matches("\\d{6}")) {
                    System.out.println(
                        "Invalid input. Enter exactly 6 digits."
                    );
                    continue;
                }

                System.out.println();

                String feedback = service.submitGuess(guess);

                System.out.println(feedback);
                System.out.println();

                if (feedback.contains("Congratulations!") ||
                    feedback.contains("Maximum attempts reached")) {
                    break;
                }
            }

            System.out.println("Game terminated.");

            sc.close();

        } catch (Exception e) {

            System.out.println("Client Error: " + e.getMessage());

            e.printStackTrace();
        }
    }
}
