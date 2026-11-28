import java.io.*;
import java.net.*;
import java.util.*;

public class GameServer {
    private static int activePort = 12345;
    private static ServerSocket serverSocket = null;
    
    private static Set<ClientHandler> clients = Collections.synchronizedSet(new HashSet<>());
    private static List<String> words = Arrays.asList("java", "socket", "thread", "server", "coding", "gamer", "guess", "stream", "logic", "network");
    private static String currentWord = "";
    private static int targetNumber = 50;
    
    // Tournament states
    private static boolean tournamentActive = false;
    private static boolean roundRunning = false;
    
    private static int roundTimerSeconds = 30;
    private static int totalRounds = 3;
    private static int currentRoundNum = 0;
    private static String gameMode = "WORD";

    public static void main(String[] args) {
        activePort = 12345;
        while (activePort < 12355) {
            try {
                serverSocket = new ServerSocket(activePort);
                break;
            } catch (IOException e) {
                activePort++;
            }
        }

        System.out.println("=== GAME SERVER STARTED ON PORT " + activePort + " ===");
        try {
            InetAddress localHost = InetAddress.getLocalHost();
            System.out.println("👉 SHARE THIS HOST CODE WITH PLAYERS: " + localHost.getHostAddress() + ":" + activePort);
        } catch (UnknownHostException e) {
            System.out.println("👉 SHARE THIS HOST CODE WITH PLAYERS: localhost:" + activePort);
        }

        try {
            while (true) {
                Socket socket = serverSocket.accept();
                boolean isFirst = clients.isEmpty();
                ClientHandler clientHandler = new ClientHandler(socket, isFirst);
                clients.add(clientHandler);
                new Thread(clientHandler).start();
                broadcastPlayerList();
            }
        } catch (IOException e) {
            // Server socket closed
        }
    }

    public static int getActivePort() {
        return activePort;
    }

    public static void broadcast(String message) {
        synchronized (clients) {
            for (ClientHandler client : clients) {
                client.sendMessage(message);
            }
        }
    }

    public static void updateSettings(int timer, int rounds, String mode) {
        roundTimerSeconds = timer;
        totalRounds = rounds;
        gameMode = mode;
        broadcast("MSG:⚙️ Host changed settings (Mode: " + mode + ", Timer: " + timer + "s, Rounds: " + rounds + ").");
        resetAllReadyStates();
    }

    public static void broadcastPlayerList() {
        synchronized (clients) {
            StringBuilder sb = new StringBuilder("PLAYERS:");
            for (ClientHandler c : clients) {
                if (c.getUsername() != null && !c.getUsername().equals("null")) {
                    String status = c.isReady() ? " (Ready)" : " (Not Ready)";
                    if (c.isHost()) status += " [HOST]";
                    sb.append(c.getUsername()).append(status).append(",");
                }
            }
            broadcast(sb.toString());
            broadcastRankings();
        }
    }

    public static void broadcastRankings() {
        synchronized (clients) {
            List<ClientHandler> sorted = new ArrayList<>(clients);
            sorted.sort((a, b) -> Integer.compare(b.getScore(), a.getScore()));
            
            StringBuilder sb = new StringBuilder("RANKINGS:");
            int rank = 1;
            for (ClientHandler c : sorted) {
                if (c.getUsername() != null && !c.getUsername().equals("null")) {
                    sb.append(rank).append(". ").append(c.getUsername())
                      .append(" - ").append(c.getScore()).append(" pts\\n");
                    rank++;
                }
            }
            broadcast(sb.toString());
        }
    }

    public static boolean areAllReady() {
        synchronized (clients) {
            if (clients.size() < 2) return false;
            return clients.stream().allMatch(ClientHandler::isReady);
        }
    }

    public static void startGame(ClientHandler requester) {
        if (!requester.isHost()) {
            requester.sendMessage("MSG:❌ Only the host can start the game!");
            return;
        }
        if (clients.size() < 2) {
            requester.sendMessage("MSG:❌ Cannot start! There must be at least 2 players in the lobby.");
            return;
        }
        if (!areAllReady()) {
            requester.sendMessage("MSG:❌ Cannot start! Not all players are ready.");
            return;
        }
        if (tournamentActive) {
            requester.sendMessage("MSG:⚠️ Tournament is already running!");
            return;
        }

        tournamentActive = true;
        currentRoundNum = 0;
        broadcast("MSG:🎮 Tournament started by Host! Mode: " + gameMode);
        new Thread(GameServer::runGameLoop).start();
    }

    private static void runGameLoop() {
        Random random = new Random();
        try {
            // Clean sequential loop over each round in the tournament
            for (currentRoundNum = 1; currentRoundNum <= totalRounds && tournamentActive; currentRoundNum++) {
                roundRunning = true;
                
                if (gameMode.equals("WORD")) {
                    currentWord = words.get(random.nextInt(words.size()));
                    broadcast("ROUND_START:Round " + currentRoundNum + " of " + totalRounds + " [Guessing Word] (" + currentWord.length() + " letters).");
                } else {
                    targetNumber = random.nextInt(100) + 1;
                    broadcast("ROUND_START:Round " + currentRoundNum + " of " + totalRounds + " [Guessing Number] (Between 1 and 100).");
                }

                // Fresh timer countdown starting from full duration for each round
                int timeLeft = roundTimerSeconds;
                while (timeLeft >= 0 && roundRunning && tournamentActive) {
                    broadcast("TIMER:" + timeLeft);
                    if (timeLeft == 0) break;
                    Thread.sleep(1000);
                    timeLeft--;
                }

                if (tournamentActive && roundRunning) {
                    roundRunning = false;
                    String reveal = gameMode.equals("WORD") ? currentWord.toUpperCase() : String.valueOf(targetNumber);
                    broadcast("ROUND_OVER:Round " + currentRoundNum + " over! Time's up. The answer was: " + reveal);
                    broadcast("TIMER:0");
                    broadcastRankings();
                }

                if (currentRoundNum < totalRounds && tournamentActive) {
                    Thread.sleep(3000); // 3-second intermission between rounds
                }
            }

            if (tournamentActive) {
                tournamentActive = false;
                roundRunning = false;
                announceOverallWinner();
                resetAllReadyStates();
            }
        } catch (InterruptedException e) {
            e.printStackTrace();
        }
    }

    public static synchronized void checkGuess(ClientHandler player, String guess) {
        if (!roundRunning) {
            player.sendMessage("MSG:⏳ Wait for an active round to start guessing!");
            return;
        }

        if (gameMode.equals("WORD")) {
            if (guess.equalsIgnoreCase(currentWord)) {
                roundRunning = false; // Ends this round immediately, triggering transition to next round or intermission
                player.addScore(10);
                broadcast("WINNER:🎉 " + player.getUsername() + " guessed the word " + currentWord.toUpperCase() + "! (+10 pts)");
                broadcastRankings();
            } else {
                player.sendMessage("MSG:❌ Incorrect guess: '" + guess + "'.");
            }
        } else {
            try {
                int numGuess = Integer.parseInt(guess.trim());
                if (numGuess < 1 || numGuess > 100) {
                    player.sendMessage("MSG:❌ Invalid guess! Please enter a number between 1 and 100.");
                    return;
                }

                if (numGuess == targetNumber) {
                    roundRunning = false; // Ends this round immediately
                    player.addScore(10);
                    broadcast("WINNER:🎉 " + player.getUsername() + " guessed the number " + targetNumber + "! (+10 pts)");
                    broadcastRankings();
                } else if (numGuess < targetNumber) {
                    broadcast("MSG:📉 " + player.getUsername() + " guessed " + numGuess + ": Too Low!");
                } else {
                    broadcast("MSG:📈 " + player.getUsername() + " guessed " + numGuess + ": Too High!");
                }
            } catch (NumberFormatException e) {
                player.sendMessage("MSG:❌ Invalid guess! Please enter a valid number (1-100).");
            }
        }
    }

    private static void announceOverallWinner() {
        synchronized (clients) {
            List<ClientHandler> sorted = new ArrayList<>(clients);
            sorted.sort((a, b) -> Integer.compare(b.getScore(), a.getScore()));
            if (!sorted.isEmpty()) {
                ClientHandler winner = sorted.get(0);
                broadcast("GAME_OVER:🏆 TOURNAMENT OVER! The overall winner is " + winner.getUsername() + " with " + winner.getScore() + " points!");
            }
        }
    }

    public static void resetAllReadyStates() {
        synchronized (clients) {
            for (ClientHandler c : clients) {
                c.setReady(false);
            }
        }
        broadcast("MSG:🔄 All players must Ready Up again!");
        broadcastPlayerList();
    }

    public static void handlePlayerLeave(ClientHandler client) {
        boolean wasHost = client.isHost();
        clients.remove(client);
        
        if (wasHost) {
            broadcast("SHUTDOWN:Host left the game. Connection lost to the server.");
            try {
                if (serverSocket != null) serverSocket.close();
            } catch (IOException e) {}
            synchronized (clients) {
                for (ClientHandler c : clients) {
                    c.closeConnection();
                }
            }
            clients.clear();
            System.exit(0);
        } else {
            if (client.getUsername() != null && !client.getUsername().equals("null")) {
                broadcast("LOBBY:" + client.getUsername() + " left the game.");
            }
            if (tournamentActive) {
                tournamentActive = false;
                roundRunning = false;
                broadcast("MSG:⚠️ A player left! The active tournament has been stopped.");
            }
            resetAllReadyStates();
            broadcastPlayerList();
        }
    }

    public static boolean isGameRunning() {
        return tournamentActive;
    }
}