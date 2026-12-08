
import java.rmi.Remote;
import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.util.UUID;

interface GameService extends Remote {

    String registerPlayer() throws RemoteException;

    String makeMove(String playerId, int row, int col)
            throws RemoteException;

    String getGameState() throws RemoteException;
}

class ServiceImpl extends UnicastRemoteObject implements GameService {

    private final char[][] board = {
        {'-', '-', '-'},
        {'-', '-', '-'},
        {'-', '-', '-'}
    };

    private String playerX = null;
    private String playerO = null;

    private char currentTurn = 'X';

    private String gameStatus = "WAITING";
    private String winner = null;

    protected ServiceImpl() throws RemoteException {
        super();
    }

    @Override
    public synchronized String registerPlayer() {

        if (playerX == null) {
            playerX = UUID.randomUUID().toString();
            return "REGISTERED: Player X | ID: " + playerX;
        }

        if (playerO == null) {
            playerO = UUID.randomUUID().toString();
            gameStatus = "IN_PROGRESS";
            return "REGISTERED: Player O | ID: " + playerO;
        }

        return "ERROR: Game is full. Two players already registered.";
    }

    @Override
    public synchronized String makeMove(
            String playerId, int row, int col) {

        if (!gameStatus.equals("IN_PROGRESS")) {
            return "ERROR: Game is not in progress.";
        }

        if (!playerId.equals(playerX) && !playerId.equals(playerO)) {
            return "ERROR: Invalid player.";
        }

        if (row < 0 || row > 2 || col < 0 || col > 2) {
            return "ERROR: Invalid board position.";
        }

        char playerSymbol = playerId.equals(playerX) ? 'X' : 'O';

        if (playerSymbol != currentTurn) {
            return "ERROR: It is Player " + currentTurn + "'s turn.";
        }

        if (board[row][col] != '-') {
            return "ERROR: Cell is already occupied.";
        }

        board[row][col] = playerSymbol;

        if (checkWinner(playerSymbol)) {
            winner = String.valueOf(playerSymbol);
            gameStatus = "PLAYER_" + playerSymbol + "_WON";

            return "Player " + playerSymbol + " wins!\n" + getBoard();
        }

        if (isBoardFull()) {
            gameStatus = "DRAW";
            return "Game ended in a draw!\n" + getBoard();
        }

        currentTurn = currentTurn == 'X' ? 'O' : 'X';

        return "MOVE SUCCESSFUL\n" + getBoard()
                + "\nNext turn: Player " + currentTurn;
    }

    private boolean checkWinner(char symbol) {

        for (int i = 0; i < 3; i++) {

            if (board[i][0] == symbol &&
                board[i][1] == symbol &&
                board[i][2] == symbol) {
                return true;
            }

            if (board[0][i] == symbol &&
                board[1][i] == symbol &&
                board[2][i] == symbol) {
                return true;
            }
        }

        if (board[0][0] == symbol &&
            board[1][1] == symbol &&
            board[2][2] == symbol) {
            return true;
        }

        if (board[0][2] == symbol &&
            board[1][1] == symbol &&
            board[2][0] == symbol) {
            return true;
        }

        return false;
    }

    private boolean isBoardFull() {

        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {

                if (board[i][j] == '-') {
                    return false;
                }
            }
        }

        return true;
    }

    private String getBoard() {

        StringBuilder result = new StringBuilder();

        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {
                result.append(board[i][j]).append(" ");
            }
            result.append("\n");
        }

        return result.toString();
    }

    @Override
    public synchronized String getGameState() {

        return "GAME STATUS: " + gameStatus
                + "\nCURRENT TURN: " + currentTurn
                + "\nWINNER: " + winner
                + "\nBOARD:\n" + getBoard();
    }
}
