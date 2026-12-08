
import java.rmi.Remote;
import java.rmi.RemoteException;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.rmi.server.UnicastRemoteObject;

interface EvaluationService extends Remote {

    int[] evaluate(String guess) throws RemoteException;
}

class Server1Service extends UnicastRemoteObject
        implements EvaluationService {

    private final String secretPart;

    protected Server1Service(String secretPart)
            throws RemoteException {

        super();
        this.secretPart = secretPart;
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
            char guessedDigit = guess.charAt(i);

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

public class server1 {

    public static void main(String[] args) {

        try {

            String secretPart = "729";

            Server1Service service = new Server1Service(secretPart);

            Registry registry =LocateRegistry.createRegistry(1100);

            registry.rebind("server1", service);

            System.out.println("Server 1 Started!");
            System.out.println("Port: 1100");
            System.out.println("Evaluating first 3 digits...");
            System.out.println("Waiting for requests...");

        } catch (Exception e) {

            System.out.println(
                "Server 1 Error: " + e.getMessage()
            );

            e.printStackTrace();
        }
    }
}
