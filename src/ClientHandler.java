import java.io.*;
import java.net.*;
import java.util.Random;

public class ClientHandler implements Runnable {
    private Socket socket;
    private PrintWriter out;
    private BufferedReader in;
    private String username;
    private int score = 0;
    private boolean isReady = false;
    private boolean isHost = false;
    private boolean disconnected = false;

    public ClientHandler(Socket socket, boolean isHost) {
        this.socket = socket;
        this.isHost = isHost;
    }

    @Override
    public void run() {
        try {
            in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            out = new PrintWriter(socket.getOutputStream(), true);

            if (isHost) {
                out.println("ROLE:HOST");
            } else {
                out.println("ROLE:PLAYER");
            }

            this.username = in.readLine();
            if (this.username == null || this.username.trim().isEmpty() || this.username.equals("null")) {
                this.username = "Player_" + new Random().nextInt(900);
            }

            GameServer.broadcast("LOBBY:" + username + " joined the lobby.");
            GameServer.broadcastPlayerList();

            String inputLine;
            while ((inputLine = in.readLine()) != null) {
                if (inputLine.equals("DISCONNECT")) {
                    break;
                } else if (inputLine.startsWith("GUESS:")) {
                    String guess = inputLine.substring(6).trim();
                    GameServer.checkGuess(this, guess);
                } else if (inputLine.equals("READY")) {
                    if (GameServer.isGameRunning()) {
                        sendMessage("MSG:⚠️ Cannot change ready status while tournament is running!");
                    } else {
                        this.isReady = !this.isReady;
                        GameServer.broadcast("MSG:📢 " + username + (isReady ? " is READY!" : " is NOT ready."));
                        GameServer.broadcastPlayerList();
                    }
                } else if (inputLine.equals("START_GAME")) {
                    GameServer.startGame(this);
                } else if (inputLine.startsWith("SETTINGS:")) {
                    if (!isHost) {
                        sendMessage("MSG:❌ Only the host can change game settings!");
                    } else if (GameServer.isGameRunning()) {
                        sendMessage("MSG:⚠️ Cannot change settings while tournament is running!");
                    } else {
                        String[] parts = inputLine.substring(9).split(":");
                        if (parts.length >= 3) {
                            try {
                                int timer = Integer.parseInt(parts[0]);
                                int rounds = Integer.parseInt(parts[1]);
                                String mode = parts[2];
                                GameServer.updateSettings(timer, rounds, mode);
                            } catch (NumberFormatException e) {
                                sendMessage("MSG:❌ Invalid settings values.");
                            }
                        }
                    }
                }
            }
        } catch (IOException e) {
            // Disconnected
        } finally {
            synchronized (this) {
                if (!disconnected) {
                    disconnected = true;
                    GameServer.handlePlayerLeave(this);
                }
            }
            closeConnection();
        }
    }

    public void sendMessage(String msg) {
        if (out != null) out.println(msg);
    }

    public void closeConnection() {
        try {
            if (socket != null) socket.close();
        } catch (IOException e) {}
    }

    public String getUsername() { return username; }
    public int getScore() { return score; }
    public boolean isReady() { return isReady; }
    public void setReady(boolean ready) { this.isReady = ready; }
    public boolean isHost() { return isHost; }
    public void setHost(boolean host) { this.isHost = host; }
    public void addScore(int pts) { this.score += pts; }
}