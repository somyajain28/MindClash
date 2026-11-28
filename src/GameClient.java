import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.*;
import java.net.*;
import java.util.*;

public class GameClient {
    private static final Color BG_DARK = new Color(30, 30, 46);
    private static final Color PANEL_BG = new Color(40, 42, 54);
    private static final Color TEXT_LIGHT = new Color(205, 214, 244);
    private static final Color ACCENT_BLUE = new Color(137, 180, 250);
    private static final Color ACCENT_GREEN = new Color(166, 227, 161);
    private static final Color ACCENT_RED = new Color(243, 139, 168);
    private static final Font MAIN_FONT = new Font("Segoe UI", Font.PLAIN, 14);
    private static final Font BOLD_FONT = new Font("Segoe UI", Font.BOLD, 14);

    private static PrintWriter out;
    private static JTextArea chatArea;
    private static JTextArea leaderboardArea;
    private static JLabel hostCodeLabel;
    private static JLabel timerLabel;
    private static JButton startBtn;
    private static JButton readyBtn;
    private static JPanel hostSettingsPanel;
    private static JTextField timerField;
    private static JTextField roundsField;
    private static JComboBox<String> modeBox;
    private static boolean isHost = false;
    private static boolean gameStarted = false;
    private static JFrame gameFrame;

    public static void main(String[] args) {
        SwingUtilities.invokeLater(GameClient::showStartupMenu);
    }

    private static void showStartupMenu() {
        JFrame menuFrame = new JFrame("MindClash - Menu");
        menuFrame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        menuFrame.setSize(380, 260);
        menuFrame.setLocationRelativeTo(null);
        menuFrame.getContentPane().setBackground(BG_DARK);
        menuFrame.setLayout(new GridBagLayout());

        JPanel panel = new JPanel();
        panel.setBackground(PANEL_BG);
        panel.setBorder(new EmptyBorder(20, 20, 20, 20));
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));

        JLabel title = new JLabel("🎮 MINDCLASH");
        title.setFont(new Font("Segoe UI", Font.BOLD, 20));
        title.setForeground(ACCENT_BLUE);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);

        JButton hostBtn = new JButton("Host Game");
        hostBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        hostBtn.setBackground(ACCENT_GREEN);
        hostBtn.setFont(BOLD_FONT);

        JButton joinBtn = new JButton("Join Game");
        joinBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        joinBtn.setBackground(ACCENT_BLUE);
        joinBtn.setFont(BOLD_FONT);

        panel.add(title);
        panel.add(Box.createVerticalStrut(20));
        panel.add(hostBtn);
        panel.add(Box.createVerticalStrut(10));
        panel.add(joinBtn);
        menuFrame.add(panel);
        menuFrame.setVisible(true);

        hostBtn.addActionListener(e -> {
            String name = JOptionPane.showInputDialog(menuFrame, "Enter your Host Name:", "Host_" + new Random().nextInt(900));
            if (name != null && !name.trim().isEmpty()) {
                menuFrame.dispose();
                new Thread(() -> GameServer.main(new String[0])).start();
                
                try { Thread.sleep(200); } catch (Exception ex) {}
                int port = GameServer.getActivePort();
                
                launchGameWindow("localhost:" + port, name.trim(), true);
            }
        });

        joinBtn.addActionListener(e -> {
            String code = JOptionPane.showInputDialog(menuFrame, "Enter Host Code / IP (e.g. localhost:12345 or 192.168.1.10:12345):", "localhost:12345");
            if (code != null && !code.trim().isEmpty()) {
                String name = JOptionPane.showInputDialog(menuFrame, "Enter your Name:", "Player_" + new Random().nextInt(900));
                if (name != null && !name.trim().isEmpty()) {
                    menuFrame.dispose();
                    launchGameWindow(code.trim(), name.trim(), false);
                }
            }
        });
    }

    private static void launchGameWindow(String hostTarget, String username, boolean hostStatus) {
        isHost = hostStatus;
        
        String serverIp = "localhost";
        int serverPort = 12345;
        if (hostTarget.contains(":")) {
            String[] parts = hostTarget.split(":");
            serverIp = parts[0];
            try {
                serverPort = Integer.parseInt(parts[1]);
            } catch (NumberFormatException e) {
                serverPort = 12345;
            }
        } else {
            serverIp = hostTarget;
        }

        gameFrame = new JFrame("MindClash Arena — " + username + (isHost ? " [HOST]" : ""));
        gameFrame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        
        gameFrame.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                if (out != null) {
                    out.println("DISCONNECT");
                }
            }
        });

        gameFrame.setSize(920, 560);
        gameFrame.setLocationRelativeTo(null);
        gameFrame.getContentPane().setBackground(BG_DARK);
        gameFrame.setLayout(new BorderLayout(10, 10));

        JPanel topPanel = new JPanel(new BorderLayout());
        topPanel.setBackground(PANEL_BG);
        topPanel.setBorder(new EmptyBorder(8, 12, 8, 12));

        JPanel topLeftSubPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 15, 0));
        topLeftSubPanel.setOpaque(false);

        JLabel statusLabel = new JLabel("User: " + username);
        statusLabel.setFont(BOLD_FONT);
        statusLabel.setForeground(ACCENT_GREEN);
        topLeftSubPanel.add(statusLabel);

        String displayCode = isHost ? getLocalIP() + ":" + serverPort : serverIp + ":" + serverPort;
        hostCodeLabel = new JLabel("🔑 Host Code: " + displayCode);
        hostCodeLabel.setFont(BOLD_FONT);
        hostCodeLabel.setForeground(ACCENT_BLUE);
        topLeftSubPanel.add(hostCodeLabel);

        topPanel.add(topLeftSubPanel, BorderLayout.WEST);

        timerLabel = new JLabel("⏱️ Time: --");
        timerLabel.setFont(new Font("Segoe UI", Font.BOLD, 16));
        timerLabel.setForeground(ACCENT_RED);
        topPanel.add(timerLabel, BorderLayout.EAST);

        gameFrame.add(topPanel, BorderLayout.NORTH);

        JPanel centerPanel = new JPanel(new BorderLayout(10, 0));
        centerPanel.setBackground(BG_DARK);
        centerPanel.setBorder(new EmptyBorder(0, 10, 0, 10));

        chatArea = new JTextArea();
        chatArea.setEditable(false);
        chatArea.setBackground(PANEL_BG);
        chatArea.setForeground(TEXT_LIGHT);
        chatArea.setFont(MAIN_FONT);
        JScrollPane chatScroll = new JScrollPane(chatArea);
        chatScroll.setBorder(BorderFactory.createTitledBorder(null, " Live Feed & Lobby ", 0, 0, BOLD_FONT, ACCENT_BLUE));
        centerPanel.add(chatScroll, BorderLayout.CENTER);

        leaderboardArea = new JTextArea(15, 16);
        leaderboardArea.setEditable(false);
        leaderboardArea.setBackground(PANEL_BG);
        leaderboardArea.setForeground(TEXT_LIGHT);
        leaderboardArea.setFont(MAIN_FONT);
        leaderboardArea.setText("--- RANKINGS ---\nWaiting...");
        JScrollPane lbScroll = new JScrollPane(leaderboardArea);
        lbScroll.setBorder(BorderFactory.createTitledBorder(null, " Player Rankings ", 0, 0, BOLD_FONT, ACCENT_GREEN));
        centerPanel.add(lbScroll, BorderLayout.EAST);

        gameFrame.add(centerPanel, BorderLayout.CENTER);

        hostSettingsPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 5));
        hostSettingsPanel.setBackground(PANEL_BG);
        hostSettingsPanel.setBorder(BorderFactory.createTitledBorder(null, " Host Settings ", 0, 0, BOLD_FONT, ACCENT_BLUE));
        
        JLabel mLbl = new JLabel("Mode:");
        mLbl.setForeground(TEXT_LIGHT);
        mLbl.setFont(MAIN_FONT);
        hostSettingsPanel.add(mLbl);

        modeBox = new JComboBox<>(new String[]{"WORD", "NUMBER"});
        modeBox.setFont(MAIN_FONT);
        hostSettingsPanel.add(modeBox);

        JLabel tLbl = new JLabel("Timer(s):");
        tLbl.setForeground(TEXT_LIGHT);
        tLbl.setFont(MAIN_FONT);
        hostSettingsPanel.add(tLbl);

        timerField = new JTextField("30", 3);
        timerField.setFont(MAIN_FONT);
        hostSettingsPanel.add(timerField);

        JLabel rLbl = new JLabel("Rounds:");
        rLbl.setForeground(TEXT_LIGHT);
        rLbl.setFont(MAIN_FONT);
        hostSettingsPanel.add(rLbl);

        roundsField = new JTextField("3", 3);
        roundsField.setFont(MAIN_FONT);
        hostSettingsPanel.add(roundsField);

        JButton applySettingsBtn = new JButton("Apply Settings");
        applySettingsBtn.setBackground(ACCENT_BLUE);
        applySettingsBtn.setFont(BOLD_FONT);
        hostSettingsPanel.add(applySettingsBtn);

        startBtn = new JButton("Start Tournament 🚀");
        startBtn.setFont(BOLD_FONT);
        startBtn.setBackground(ACCENT_GREEN);
        startBtn.setEnabled(false);
        hostSettingsPanel.add(startBtn);

        if (!isHost) {
            hostSettingsPanel.setVisible(false);
        }

        JPanel bottomContainer = new JPanel(new BorderLayout(5, 5));
        bottomContainer.setBackground(BG_DARK);
        bottomContainer.add(hostSettingsPanel, BorderLayout.NORTH);

        JPanel guessPanel = new JPanel(new BorderLayout(8, 8));
        guessPanel.setBackground(BG_DARK);
        guessPanel.setBorder(new EmptyBorder(5, 10, 10, 10));

        readyBtn = new JButton("Ready Up 🟢");
        readyBtn.setFont(BOLD_FONT);
        readyBtn.setBackground(ACCENT_GREEN);
        guessPanel.add(readyBtn, BorderLayout.WEST);

        JTextField inputField = new JTextField();
        inputField.setBackground(PANEL_BG);
        inputField.setForeground(TEXT_LIGHT);
        inputField.setFont(MAIN_FONT);
        guessPanel.add(inputField, BorderLayout.CENTER);

        JButton sendBtn = new JButton("Guess / Submit");
        sendBtn.setFont(BOLD_FONT);
        sendBtn.setBackground(ACCENT_BLUE);
        guessPanel.add(sendBtn, BorderLayout.EAST);

        bottomContainer.add(guessPanel, BorderLayout.SOUTH);
        gameFrame.add(bottomContainer, BorderLayout.SOUTH);
        gameFrame.setVisible(true);

        readyBtn.addActionListener(e -> {
            if (out != null && !gameStarted) {
                out.println("READY");
            }
        });

        applySettingsBtn.addActionListener(e -> {
            if (out != null && isHost) {
                try {
                    int t = Integer.parseInt(timerField.getText().trim());
                    int r = Integer.parseInt(roundsField.getText().trim());
                    String m = (String) modeBox.getSelectedItem();
                    out.println("SETTINGS:" + t + ":" + r + ":" + m);
                } catch (NumberFormatException ex) {
                    JOptionPane.showMessageDialog(gameFrame, "Please enter valid numeric values for timer and rounds.", "Invalid Input", JOptionPane.ERROR_MESSAGE);
                }
            }
        });

        startBtn.addActionListener(e -> {
            if (out != null && isHost) {
                out.println("START_GAME");
            }
        });

        Runnable submitGuess = () -> {
            String guess = inputField.getText().trim();
            if (!guess.isEmpty() && out != null) {
                out.println("GUESS:" + guess);
                inputField.setText("");
            }
        };

        sendBtn.addActionListener(e -> submitGuess.run());
        inputField.addActionListener(e -> submitGuess.run());

        final String finalIp = serverIp;
        final int finalPort = serverPort;

        new Thread(() -> {
            try (Socket socket = new Socket(finalIp, finalPort);
                 BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {
                
                out = new PrintWriter(socket.getOutputStream(), true);
                
                String roleMsg = in.readLine();
                if (roleMsg != null && roleMsg.startsWith("ROLE:")) {
                    if (roleMsg.equals("ROLE:HOST")) {
                        isHost = true;
                        SwingUtilities.invokeLater(() -> {
                            gameFrame.setTitle("MindClash Arena — " + username + " [HOST]");
                            hostSettingsPanel.setVisible(true);
                            hostCodeLabel.setText("🔑 Host Code: " + getLocalIP() + ":" + finalPort);
                        });
                    } else {
                        isHost = false;
                        SwingUtilities.invokeLater(() -> {
                            gameFrame.setTitle("MindClash Arena — " + username);
                            hostSettingsPanel.setVisible(false);
                        });
                    }
                }

                out.println(username);
                appendLog("✅ Connected successfully as " + username + "! Click 'Ready Up' when you are ready.");

                String response;
                while ((response = in.readLine()) != null) {
                    if (response.startsWith("SHUTDOWN:")) {
                        String shutdownMsg = response.substring(9);
                        JOptionPane.showMessageDialog(gameFrame, shutdownMsg, "Connection Lost", JOptionPane.WARNING_MESSAGE);
                        System.exit(0);
                    } else if (response.equals("ROLE:HOST")) {
                        isHost = true;
                        SwingUtilities.invokeLater(() -> {
                            gameFrame.setTitle("MindClash Arena — " + username + " [HOST]");
                            hostSettingsPanel.setVisible(true);
                            hostCodeLabel.setText("🔑 Host Code: " + getLocalIP() + ":" + finalPort);
                            appendLog("👑 You are now the new Host!");
                        });
                    } else if (response.startsWith("LOBBY:") || response.startsWith("MSG:")) {
                        appendLog("📢 " + response.substring(6));
                    } else if (response.startsWith("ROUND_START:")) {
                        gameStarted = true;
                        SwingUtilities.invokeLater(() -> {
                            readyBtn.setEnabled(false);
                            readyBtn.setText("Locked 🔒");
                            if (isHost) startBtn.setEnabled(false);
                        });
                        appendLog("\n🟢 " + response.substring(12));
                    } else if (response.startsWith("TIMER:")) {
                        String timeVal = response.substring(6);
                        SwingUtilities.invokeLater(() -> timerLabel.setText("⏱️ Time: " + timeVal + "s"));
                    } else if (response.startsWith("WINNER:")) {
                        appendLog("🎉 " + response.substring(7));
                    } else if (response.startsWith("ROUND_OVER:")) {
                        appendLog("🔴 " + response.substring(11));
                        SwingUtilities.invokeLater(() -> timerLabel.setText("⏱️ Time: --"));
                    } else if (response.startsWith("RANKINGS:")) {
                        String rankText = response.substring(9).replace("\\n", "\n");
                        SwingUtilities.invokeLater(() -> leaderboardArea.setText(rankText));
                    } else if (response.startsWith("PLAYERS:")) {
                        String playersStr = response.substring(8);
                        appendLog("👥 Lobby Status: " + playersStr);
                        
                        if (!playersStr.contains("Not Ready")) {
                            gameStarted = false;
                        }

                        SwingUtilities.invokeLater(() -> {
                            if (!gameStarted) {
                                readyBtn.setEnabled(true);
                                boolean isCurrentlyReady = playersStr.contains(username + " (Ready)");
                                readyBtn.setText(isCurrentlyReady ? "Unready 🔴" : "Ready Up 🟢");
                            }
                        });

                        if (isHost && !gameStarted) {
                            boolean allReady = true;
                            int playerCount = 0;
                            String[] pList = playersStr.split(",");
                            if (pList.length == 0 || (pList.length == 1 && pList[0].isEmpty())) {
                                allReady = false;
                            } else {
                                for (String p : pList) {
                                    if (!p.trim().isEmpty()) {
                                        playerCount++;
                                        if (!p.contains("(Ready)")) {
                                            allReady = false;
                                        }
                                    }
                                }
                            }
                            boolean canStart = allReady && playerCount >= 2;
                            SwingUtilities.invokeLater(() -> startBtn.setEnabled(canStart));
                        }
                    } else if (response.startsWith("GAME_OVER:")) {
                        String gameOverMsg = response.substring(10);
                        gameStarted = false;
                        appendLog("\n" + gameOverMsg);
                        SwingUtilities.invokeLater(() -> {
                            timerLabel.setText("⏱️ Time: --");
                            readyBtn.setEnabled(true);
                            readyBtn.setText("Ready Up 🟢");
                            if (isHost) startBtn.setEnabled(false);
                            JOptionPane.showMessageDialog(gameFrame, gameOverMsg, "Tournament Over", JOptionPane.INFORMATION_MESSAGE);
                        });
                    } else {
                        appendLog(response);
                    }
                }
            } catch (IOException e) {
                appendLog("❌ Connection lost to server.");
            }
        }).start();
    }

    private static String getLocalIP() {
        try {
            return InetAddress.getLocalHost().getHostAddress();
        } catch (Exception e) {
            return "localhost";
        }
    }

    private static void appendLog(String text) {
        SwingUtilities.invokeLater(() -> {
            chatArea.append(text + "\n");
            chatArea.setCaretPosition(chatArea.getDocument().getLength());
        });
    }
}