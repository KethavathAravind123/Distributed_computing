
import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;

class Server2Service extends UnicastRemoteObject
        implements EvaluationService {

    private final String secretPart = "451";

    protected Server2Service() throws RemoteException {
        super();
    }

    @Override
    public int[] evaluate(String guess) throws RemoteException {

        if (guess == null || !guess.matches("\\d{6}")) {
            throw new RemoteException("Invalid guess");
        }

        int correctPosition = 0;
        int correctWrongPosition = 0;

        for (int i = 0; i < 3; i++) {

            char secretDigit = secretPart.charAt(i);
            char guessedDigit = guess.charAt(i + 3);

            if (secretDigit == guessedDigit) {

                correctPosition++;

            } else if (guess.indexOf(secretDigit) != -1) {

                correctWrongPosition++;
            }
        }

        System.out.println("Received guess: " + guess);

        System.out.println(
            "Correct positions: " + correctPosition
        );

        System.out.println(
            "Correct digits in wrong positions: "
            + correctWrongPosition
        );

        return new int[] {
            correctPosition,
            correctWrongPosition
        };
    }
}

public class server2 {

    public static void main(String[] args) {

        try {

            Server2Service service = new Server2Service();

            Registry registry = LocateRegistry.createRegistry(1101);

            registry.rebind("Server2", service);

            System.out.println("Server 2 Started!");
            System.out.println("Port: 1101");
            System.out.println("Evaluating last 3 digits...");
            System.out.println("Waiting for requests...");

        } catch (Exception e) {

            System.out.println(
                "Server 2 Error: " + e.getMessage()
            );

            e.printStackTrace();
        }
    }
}
