
import java.rmi.Remote;
import java.rmi.RemoteException;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.rmi.server.UnicastRemoteObject;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

interface AggregationService extends Remote {

    String submitGuess(String guess) throws RemoteException;

    String getGameState() throws RemoteException;
}

class AggregationGame extends UnicastRemoteObject implements AggregationService {

    private final EvaluationService server1;
    private final EvaluationService server2;

    private final String secretCode = "729451";

    private int attempts = 0;
    private final int maxAttempts = 10;

    private String gameStatus = "IN_PROGRESS";

    protected AggregationGame(
            EvaluationService server1,
            EvaluationService server2)
            throws RemoteException {

        super();

        this.server1 = server1;
        this.server2 = server2;
    }

    @Override
    public synchronized String submitGuess(String guess)
            throws RemoteException {

        if (!gameStatus.equals("IN_PROGRESS")) {
            return "GAME OVER: " + gameStatus;
        }

        if (guess == null || !guess.matches("\\d{6}")) {
            return "ERROR: Enter a six-digit guess.";
        }

        if (!hasUniqueDigits(guess)) {
            return "ERROR: Guess must contain unique digits.";
        }

        ExecutorService executor = Executors.newFixedThreadPool(2);

        try {

            Future<int[]> result1 = executor.submit(
                () -> server1.evaluate(guess)
            );

            Future<int[]> result2 = executor.submit(
                () -> server2.evaluate(guess)
            );

            int[] partial1 = result1.get(3, TimeUnit.SECONDS);

            int[] partial2 = result2.get(3, TimeUnit.SECONDS);

            if (partial1.length != 2 || partial2.length != 2) {
                return "ERROR: Invalid worker result.";
            }

            int correctPosition = partial1[0] + partial2[0];

            int correctWrongPosition =partial1[1] + partial2[1];

            attempts++;

            if (guess.equals(secretCode)) {

                gameStatus = "WON";

                return "Congratulations! You found the treasure!"
                        + "\nSecret code: " + secretCode
                        + "\nAttempts: " + attempts;
            }

            if (attempts >= maxAttempts) {

                gameStatus = "LOST";

                return "Game over! Maximum attempts reached."
                        + "\nSecret code was: " + secretCode;
            }

            return "Feedback:"
                    + "\nCorrect positions: " + correctPosition
                    + "\nCorrect digits in wrong positions: "
                    + correctWrongPosition
                    + "\nAttempts: " + attempts + "/" + maxAttempts
                    + "\nKeep searching!";

        } catch (Exception e) {

            return "INCOMPLETE RESULT: A computational server "
                    + "did not respond. Please try again.";

        } finally {

            executor.shutdownNow();
        }
    }

    private boolean hasUniqueDigits(String guess) {

        boolean[] seen = new boolean[10];

        for (int i = 0; i < guess.length(); i++) {

            int digit = guess.charAt(i) - '0';

            if (seen[digit]) {
                return false;
            }

            seen[digit] = true;
        }

        return true;
    }

    @Override
    public synchronized String getGameState()
            throws RemoteException {

        return "GAME STATUS: " + gameStatus
                + "\nATTEMPTS: " + attempts
                + "/" + maxAttempts;
    }
}

public class aggregation_server {

    public static void main(String[] args) {

        try {

            Registry registry1 =
                    LocateRegistry.getRegistry("localhost", 1100);

            EvaluationService server1 =
                    (EvaluationService) registry1.lookup("Server1");

            Registry registry2= 
                    LocateRegistry.getRegistry("localhost", 1101);

            EvaluationService server2 =
                    (EvaluationService) registry2.lookup("Server2");

            AggregationGame game =
                    new AggregationGame(server1, server2);

            Registry aggregationRegistry =
                    LocateRegistry.createRegistry(1099);

            aggregationRegistry.rebind(
                    "TreasureHunt", game);

            System.out.println("Aggregation Server Started!");
            System.out.println("Port: 1099");
            System.out.println("Connected to Server1 and Server2.");
            System.out.println("Waiting for player...");

        } catch (Exception e) {

            System.out.println(
                "Aggregation Server Error: " + e.getMessage()
            );

            e.printStackTrace();
        }
    }
}
