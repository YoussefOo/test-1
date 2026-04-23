import java.io.*;
import java.util.*;

public class CheckersGame {

    private final int BOARD_SIZE = 8;
    private char[][] board = new char[BOARD_SIZE][BOARD_SIZE];
    private List<String> moveHistory = new ArrayList<>();
    private Map<String, Integer> rankingTable = new HashMap<>();     // Ranking "points"
    private Map<String, int[]> playerStats = new HashMap<>();     // PlayerStats: each player's [wins, losses]
    // For multi-player modes
    private String playerName;       
    private char playerStone;        
    private boolean vsAI;  
    private boolean player1Turn;           
    private String secondPlayerName; 
    private char secondPlayerStone;  
    private boolean aiStarts;
    private DifficultyLevel aiDifficulty;
    private Turtle turtle;
    // Last move highlight
    private int lastFromRow = -1, lastFromCol = -1;
    private int lastToRow   = -1, lastToCol   = -1;

    enum DifficultyLevel { WEAK, MEDIUM, STRONG }

    public CheckersGame() {
        // Create an 800x800 pixel Turtle canvas
        turtle = new Turtle(800, 800);
        loadPlayersFromFile();         // 1) Load all players (names, wins, losses, points) from players_list.txt

    }

    public void runGame() {
        if (promptLoadGame()) {
            startGameLoop();
        } else {
            setupGame();
            startGameLoop();
        }
    }



    private boolean promptLoadGame() {
        return promptYesNo("Do you want to load a saved game? (Y/N): ") && loadGame();
    }

    /**
     * Setup either vs AI or 2-player. Then ensure all declared names
     * exist in both 'playerStats' and 'rankingTable'.
     */
    private void setupGame() {
        int mode = promptInt("Choose game mode (1 = vs AI, 2 = another player): ");
        new Scanner(System.in).nextLine(); // Clear leftover newline
        vsAI = (mode == 1);
    
        // Player #1 setup
        playerName = promptInput("Enter Player #1 name: ");
        ensurePlayerExistsInAll(playerName);
        playerStone = promptInput("Select your stones (B/W): ").equalsIgnoreCase("B") ? 'b' : 'w';
    
        if (vsAI) {
            // AI mode setup
            int diff;
            do {
                diff = promptInt("Select AI difficulty level (1 = WEAK, 2 = MEDIUM, 3 = STRONG): ");
            } while (diff < 1 || diff > 3); // Validate difficulty level input
            aiDifficulty = DifficultyLevel.values()[diff - 1];
    
            // Prompt to decide if AI starts first
            aiStarts = promptYesNo("Does AI start first? (Y/N): ");
            // System.out.println("DEBUG: aiStarts = " + aiStarts); // Debugging line
            player1Turn = !aiStarts;
            // System.out.println("DEBUG: player1Turn = " + player1Turn); // Debugging line
        } else {
            // Two-player mode setup
            secondPlayerName = promptInput("Enter Player #2 name: ");
            ensurePlayerExistsInAll(secondPlayerName);
            secondPlayerStone = (playerStone == 'b') ? 'w' : 'b';
    
            System.out.println("Player #2 (" + secondPlayerName + ") is using " + secondPlayerStone + " stones.");
    
            // Prompt to decide who starts first
            player1Turn = promptYesNo("Should " + playerName + " start first? (Y/N): ");
            System.out.println("DEBUG: player1Turn = " + player1Turn); // Debugging line
        }
    
        initializeBoard(); // Initialize the board after setup
    }
    
    

/**
     * Ensures 'name' is present in both playerStats and rankingTable.
     * If missing, initializes them to [0,0] and 0 points.
     */
    private void ensurePlayerExistsInAll(String name) {
        if (!playerStats.containsKey(name)) {
            playerStats.put(name, new int[]{0, 0});
        }
        if (!rankingTable.containsKey(name)) {
            rankingTable.put(name, 0);
        }
    }

    private void initializeBoard() {
        for (int row = 0; row < BOARD_SIZE; row++) {
            for (int col = 0; col < BOARD_SIZE; col++) {
                if ((row + col) % 2 == 1) {
                    if (row < 3) {
                        board[row][col] = 'b';
                    } else if (row > 4) {
                        board[row][col] = 'w';
                    } else {
                        board[row][col] = '.';
                    }
                } else {
                    board[row][col] = ' ';
                }
            }
        }
    }

    private void startGameLoop() {
        System.out.println(vsAI ? "Game started vs AI with difficulty: " + aiDifficulty.name().toLowerCase() : "Game started with 2 players: " + playerName + " and " + secondPlayerName);
    
        drawBoard(-1, -1, -1, -1); // Initial board drawing
    
        // Start the loop, respecting the initial value of player1Turn
        while (!checkGameOver()) {
            printBoard(); // Display the current board
            if (player1Turn) {
                // Player 1's turn
                System.out.println(playerName + "'s turn!");
                handlePlayerMove(playerName, playerStone);
            } else {
                if (vsAI) {
                    // AI's turn
                    System.out.println("AI's turn...");
                    handleAiMove();
                } else {
                    // Player 2's turn
                    System.out.println(secondPlayerName + "'s turn!");
                    handlePlayerMove(secondPlayerName, secondPlayerStone);
                }
            }
            // Toggle turns
            player1Turn = !player1Turn;
            saveGame(); // Save game state after each turn
        }
    
        System.out.println("Game over!");
        // Additional logic for handling game end (e.g., determining winners)

        if (vsAI) {
            boolean p1Won = didUserWin(playerStone);
            if (p1Won) {
                System.out.println("You won!");
                incrementWinsFor(playerName);
                updateRankingTable(playerName);
            } else {
                System.out.println("You lost!");
                incrementLossesFor(playerName);
            }
            displayRankingTable();
        } else {
            boolean p1Won = didUserWin(playerStone);
            boolean p2Won = didUserWin(secondPlayerStone);

            if (p1Won && !p2Won) {
                System.out.println(playerName + " won!");
                incrementWinsFor(playerName);
                updateRankingTable(playerName);
            } else if (p2Won && !p1Won) {
                System.out.println(secondPlayerName + " won!");
                incrementWinsFor(secondPlayerName);
                updateRankingTable(secondPlayerName);
            } else {
                System.out.println("It's a draw or unusual end!");
                incrementLossesFor(playerName);
                incrementLossesFor(secondPlayerName);
            }
            displayRankingTable();
        }

        // Save all players to players_list.txt
        savePlayersToFile();

        displayPlayerNames();
    }

    private boolean didUserWin(char userStone) {
        boolean userColorExists = false;
        boolean opponentColorExists = false;
        char opponentStone = (userStone == 'b') ? 'w' : 'b';

        for (int i=0; i<BOARD_SIZE; i++) {
            for (int j=0; j<BOARD_SIZE; j++) {
                char c = Character.toLowerCase(board[i][j]);
                if (c == userStone) userColorExists = true;
                if (c == opponentStone) opponentColorExists = true;
            }
        }
        return (userColorExists && !opponentColorExists);
    }

    // ------------------------------------------------------------------------
    // Player Moves
    // ------------------------------------------------------------------------
    /**
     * ADDED LINE: "savePlayersToFile()" after "saveGame()" so that
     * the 'save' command updates both checkers_save.txt (board)
     * AND players_list.txt (names/stats).
     */
    private void handlePlayerMove(String currentPlayerName, char currentPlayerStone) {
        while (true) {
            String move = promptInput(
                currentPlayerName + 
                "'s turn! Enter a move (e.g. c3:b4), 'save', 'last', 'ranking', or 'best': "
            );
            if (move.equalsIgnoreCase("save")) {
                // Save board state to checkers_save.txt
                saveGame();
                // ALSO save names/stats to players_list.txt
                savePlayersToFile();
                System.out.println("Game saved successfully!");
                continue;
            } 
            else if (move.equalsIgnoreCase("last")) {
                displayLastMove();
                continue;
            }
            else if (move.equalsIgnoreCase("ranking")) {
                displayRankingTable();
                continue;
            }
            // NEW: 'best' command
            else if (move.equalsIgnoreCase("best")) {
                String hint = getHintMove(currentPlayerStone);
                System.out.println("Suggested best move is: " + hint);
                continue;
            }
            else {
                if (!makeMove(move, currentPlayerStone)) {
                    System.out.println("Invalid move. Try again.");
                    continue;
                }
                moveHistory.add(move);
                updateLastMoveSquares(move);
                drawBoard(lastFromRow, lastFromCol, lastToRow, lastToCol);
                break;
            }
        }
    }

    /**
     * Method to provide a "best move" hint on-demand for the human player.
     * Uses random for WEAK/MEDIUM, short Monte Carlo for STRONG.
     */
    private String getHintMove(char currentPlayerStone) {
        if (aiDifficulty == DifficultyLevel.STRONG) {
            return aiMonteCarloHint(currentPlayerStone);
        } else {
            // WEAK or MEDIUM => pick a random valid move as a suggestion
            List<String> moves = getAllValidMoves(currentPlayerStone);
            if (moves.isEmpty()) return "No moves available";
            return moves.get(new Random().nextInt(moves.size()));
        }
    }

    /**
     * Similar to aiMonteCarloMove, but doesn't print so many AI messages.
     * Also doesn't execute on the real board—only on copies.
     */
    private String aiMonteCarloHint(char playerStone) {
        List<String> possible = getAllValidMoves(playerStone);
        if (possible.isEmpty()) {
            return "No moves available";
        }
        Map<String,Integer> moveWins = new HashMap<>();
        Map<String,Integer> moveSims = new HashMap<>();

        for (String m : possible) {
            moveWins.put(m, 0);
            moveSims.put(m, 0);

            // Do a short simulation  for "best" hint
            for (int i = 0; i < 15; i++) {
                char[][] backup = copyBoard();
                if (!makeMove(m, playerStone)) continue;
                boolean userWins = simulateRandomGame(playerStone);
                if (userWins) moveWins.put(m, moveWins.get(m) + 1);
                moveSims.put(m, moveSims.get(m) + 1);
                restoreBoard(backup);
            }
        }

        String best = null;
        double bestRate = -1;
        for (String m : possible) {
            int sims = moveSims.get(m);
            if (sims > 0) {
                double rate = (double) moveWins.get(m) / sims;
                if (rate > bestRate) {
                    bestRate = rate;
                    best = m;
                }
            }
        }
        if (best == null) {
            // fallback
            Random r = new Random();
            best = possible.get(r.nextInt(possible.size()));
        }
        return best;
    }

    private void handleAiMove() {
        System.out.println("AI's turn...");
        String aiMove;
        char aiStone = (playerStone == 'w') ? 'b' : 'w';

        try {
            if (aiDifficulty == DifficultyLevel.STRONG) {
                aiMove = aiMonteCarloMove(aiStone);
            } else {
                aiMove = aiMakeMove(aiStone);
            }

            if (aiMove == null || aiMove.isEmpty() || !makeMove(aiMove, aiStone)) {
                System.out.println("AI failed to make a move. Attempting fallback.");
                List<String> fallback = getAllValidMoves(aiStone);
                if (!fallback.isEmpty()) {
                    Random r = new Random();
                    aiMove = fallback.get(r.nextInt(fallback.size()));
                    if (!makeMove(aiMove, aiStone)) {
                        System.out.println("Fallback also failed, AI skips.");
                        return;
                    }
                } else {
                    System.out.println("AI has no valid moves and skips turn.");
                    return;
                }
            }

            System.out.println("AI played: " + aiMove);
            moveHistory.add(aiMove);
            updateLastMoveSquares(aiMove);
            drawBoard(lastFromRow, lastFromCol, lastToRow, lastToCol);

        } catch (Exception e) {
            System.out.println("Error during AI move: " + e.getMessage());
            e.printStackTrace();
        }
        printBoard();
    }

    // ------------------------------------------------------------------------
    // Wins, Losses, Ranking
    // ------------------------------------------------------------------------
    private void incrementWinsFor(String name) {
        int[] stats = playerStats.getOrDefault(name, new int[]{0,0});
        stats[0]++;
        playerStats.put(name, stats);
    }

    private void incrementLossesFor(String name) {
        int[] stats = playerStats.getOrDefault(name, new int[]{0,0});
        stats[1]++;
        playerStats.put(name, stats);
    }

    private void updateRankingTable(String winnerName) {
        String finalName = ensureUniqueName(winnerName);

        int basePoints = 1;
        int difficultyPoints;
        switch (aiDifficulty) {
            case WEAK:   difficultyPoints = 1; break;
            case MEDIUM: difficultyPoints = 2; break;
            case STRONG: difficultyPoints = 3; break;
            default:     difficultyPoints = 0; break;
        }
        int totalPoints = basePoints + difficultyPoints;

        int oldPoints = rankingTable.getOrDefault(finalName, 0);
        rankingTable.put(finalName, oldPoints + totalPoints);
    }

    private String ensureUniqueName(String proposedName) {
        if (!rankingTable.containsKey(proposedName)) {
            return proposedName;
        } else {
            System.out.println("This name is already used.");
            int suffix = 1;
            while (rankingTable.containsKey(proposedName + suffix)) {
                suffix++;
            }
            return proposedName + suffix;
        }
    }

    /**
     * Show ranking table 
     */
    private void displayRankingTable() {
        System.out.println("Ranking Table:");
        // Sort by ranking points descending
        rankingTable.entrySet()
            .stream()
            .sorted(Map.Entry.<String,Integer>comparingByValue().reversed())
            .forEach(entry -> {
                String name = entry.getKey();
                int rankingPoints = entry.getValue(); 
                int[] stats = playerStats.getOrDefault(name, new int[]{0,0});
                int w = stats[0];
                int l = stats[1];

                System.out.println(name + ": " 
                                   + rankingPoints + " points (W=" + w 
                                   + ", L=" + l + ")");
            });
    }

    /**
     * Show each player's actual wins/losses
     */
    private void displayPlayerNames() {
        System.out.println("List of Players (Name Wins Losses):");
        for (String p: playerStats.keySet()) {
            int[] stats = playerStats.get(p);
            System.out.println(p + " " + stats[0] + " " + stats[1]);
        }
    }

    // ------------------------------------------------------------------------
    // Save/Load "players_list.txt" with Wins,Losses,Points
    // ------------------------------------------------------------------------
    private void savePlayersToFile() {
        // Combine all keys
        Set<String> allPlayers = new HashSet<>(playerStats.keySet());
        allPlayers.addAll(rankingTable.keySet());

        try (PrintWriter pw = new PrintWriter(new FileWriter("players_list.txt", false))) {
            // Each line: "Name Wins Losses Points"
            for (String nm: allPlayers) {
                int[] stats = playerStats.getOrDefault(nm, new int[]{0,0});
                int wins = stats[0];
                int losses = stats[1];
                int points = rankingTable.getOrDefault(nm, 0);
                pw.println(nm + " " + wins + " " + losses + " " + points);
            }
            System.out.println("Players successfully saved to players_list.txt");
        } catch (IOException e) {
            System.out.println("Error saving players_list.txt: " + e.getMessage());
        }
    }

    private void loadPlayersFromFile() {
        File f = new File("players_list.txt");
        if (!f.exists()) {
            return; // no file yet
        }
        try (BufferedReader br = new BufferedReader(new FileReader(f))) {
            String line;
            while ((line = br.readLine()) != null) {
                String[] parts = line.split("\\s+");
                if (parts.length < 4) {
                    System.out.println("Skipping invalid line in players_list.txt: " + line);
                    continue;
                }
                String nm = parts[0];
                int w = 0, l = 0, pts = 0;
                try {
                    w = Integer.parseInt(parts[1]);
                    l = Integer.parseInt(parts[2]);
                    pts = Integer.parseInt(parts[3]);
                } catch(NumberFormatException ex) {
                    System.out.println("Skipping invalid line in players_list.txt: " + line);
                    continue;
                }
                playerStats.put(nm, new int[]{w, l});
                rankingTable.put(nm, pts);
            }
        } catch (IOException e) {
            System.out.println("Error loading players_list.txt: " + e.getMessage());
        }
    }

// ---------------------------------------
// SPEICHERN
// ---------------------------------------
private void saveGame() {
    try (PrintWriter w = new PrintWriter(new FileWriter("checkers_save.txt"))) {
        // 1) Player #1 Name
        w.println(playerName);
        // 2) Player #1 Stein
        w.println(playerStone);

        // 3) vsAI (true/false)
        w.println(vsAI);

        // 4) secondPlayerName bzw. Platzhalter, falls vsAI
        if (vsAI) {
            w.println("N/A"); // kein zweiter Spielername
        } else {
            w.println(secondPlayerName);
        }

        // 5) secondPlayerStone bzw. Platzhalter, falls vsAI
        if (vsAI) {
            w.println("N/A");
        } else {
            w.println(secondPlayerStone);
        }

        // 6) AI-Difficulty
        w.println(aiDifficulty);

        // 7) AI startet zuerst (true/false)
        w.println(aiStarts);

        // 8) Board-Zeilen
        for (char[] row : board) {
            w.println(new String(row));
        }

        // 9) Move-History
        for (String mh : moveHistory) {
            w.println(mh);
        }

        System.out.println("Game saved successfully to checkers_save.txt");
    } catch (IOException e) {
        System.out.println("Error saving game: " + e.getMessage());
    }
}

// ---------------------------------------
// LADEN
// ---------------------------------------
private boolean loadGame() {
    File saveFile = new File("checkers_save.txt");
    if (!saveFile.exists()) {
        System.out.println("I didn't find any file.");
        return false;
    }

    try (BufferedReader r = new BufferedReader(new FileReader(saveFile))) {
        // 1) Player #1 Name
        String line = r.readLine();
        if (line == null) throw new IOException("Missing Player #1 Name");
        playerName = line.trim();

        // 2) Player #1 Stein
        line = r.readLine();
        if (line == null || line.length() < 1) throw new IOException("Missing Player #1 Stone");
        playerStone = line.charAt(0);

        // 3) vsAI (true/false)
        line = r.readLine();
        if (line == null) throw new IOException("Missing vsAI flag");
        vsAI = Boolean.parseBoolean(line.trim());

        // 4) secondPlayerName (oder "N/A" falls vsAI)
        line = r.readLine();
        if (line == null) throw new IOException("Missing Player #2 Name");
        if (!"N/A".equalsIgnoreCase(line.trim())) {
            secondPlayerName = line.trim();
        } else {
            secondPlayerName = null; // Kein zweiter Spieler
        }

        // 5) secondPlayerStone (oder "N/A" falls vsAI)
        line = r.readLine();
        if (line == null) throw new IOException("Missing Player #2 Stone");
        if (!"N/A".equalsIgnoreCase(line.trim())) {
            secondPlayerStone = line.charAt(0);
        } else {
            secondPlayerStone = '\0'; // Kein zweiter Spieler
        }

        // 6) AI-Difficulty
        line = r.readLine();
        if (line == null || line.trim().isEmpty()) {
                 System.out.println("AI Difficulty not found in save file. Defaulting to WEAK.");
    aiDifficulty = DifficultyLevel.WEAK;
        } else {
            try {
                aiDifficulty = DifficultyLevel.valueOf(line.trim().toUpperCase());
            } catch (IllegalArgumentException e) {
                System.out.println("Invalid AI Difficulty in save file: " + line.trim() + ". Defaulting to WEAK.");
                aiDifficulty = DifficultyLevel.WEAK;
            }
        }

        // 7) AI startet zuerst (true/false)
        line = r.readLine();
        if (line == null) throw new IOException("Missing AI Starts Flag");
        aiStarts = Boolean.parseBoolean(line.trim());

        // 8) Board-Zeilen
        for (int i = 0; i < BOARD_SIZE; i++) {
            line = r.readLine();
            if (line == null || line.length() < BOARD_SIZE) {
                throw new IOException("Missing or incomplete board row at line " + (8 + i));
            }
            board[i] = line.substring(0, BOARD_SIZE).toCharArray();
        }

        // 9) Move-History
        moveHistory.clear();
        while ((line = r.readLine()) != null) {
            if (!line.trim().isEmpty()) {
                moveHistory.add(line.trim());
            }
        }

        System.out.println("Game successfully loaded from checkers_save.txt");
        return true;

    } catch (IllegalArgumentException e) {
        System.out.println("Error loading game: Invalid enum value - " + e.getMessage());
        return false;
    } catch (IOException e) {
        System.out.println("Error loading game: " + e.getMessage());
        return false;
    }
}


    // ------------------------------------------------------------------------
    // AI Implementation for STRONG / MEDIUM / WEAK
    // ------------------------------------------------------------------------
    private String aiMonteCarloMove(char aiPlayer) {
        System.out.println("Generating AI move using Monte Carlo...");
        List<String> possible = getAllValidMoves(aiPlayer);
        if (possible.isEmpty()) return "";

        System.out.println("Possible AI moves: " + possible);

        Map<String,Integer> moveWins = new HashMap<>();
        Map<String,Integer> moveSims = new HashMap<>();

        for (String m : possible) {
            moveWins.put(m, 0);
            moveSims.put(m, 0);

            for (int i = 0; i < 20; i++) {
                char[][] backup = copyBoard();
                if (!makeMove(m, aiPlayer)) continue;
                boolean aiWins = simulateRandomGame(aiPlayer);
                if (aiWins) moveWins.put(m, moveWins.get(m) + 1);
                moveSims.put(m, moveSims.get(m) + 1);
                restoreBoard(backup);
            }
        }

        String best = null;
        double bestRate = -1;
        for (String m : possible) {
            int sims = moveSims.get(m);
            if (sims > 0) {
                double rate = (double) moveWins.get(m) / sims;
                if (rate > bestRate) {
                    bestRate = rate;
                    best = m;
                }
            }
        }
        if (best == null) {
            System.out.println("No best move from simulations. Random fallback.");
            Random r = new Random();
            best = possible.get(r.nextInt(possible.size()));
        }
        System.out.println("AI selected move: " + best);
        return best;
    }

    private String aiMakeMove(char aiPlayer) {
        System.out.println("Generating AI move using random selection...");
        List<String> moves = getAllValidMoves(aiPlayer);
        if (moves.isEmpty()) {
            System.out.println("AI has no valid moves!");
            return "";
        }
        Random r = new Random();
        String chosen = moves.get(r.nextInt(moves.size()));
        System.out.println("AI selected move: " + chosen);
        return chosen;
    }

    // ------------------------------------------------------------------------
    // Checking/Executing Moves
    // ------------------------------------------------------------------------
    private List<String> getAllValidMoves(char player) {
        List<String> normal = new ArrayList<>();
        List<String> jump   = new ArrayList<>();

        for (int i=0; i<BOARD_SIZE; i++) {
            for (int j=0; j<BOARD_SIZE; j++) {
                if (Character.toLowerCase(board[i][j]) == player) {
                    int di = (player=='b') ? +1 : -1;
                    for (int dj=-1; dj<=1; dj+=2) {
                        int ni = i+di, nj = j+dj;
                        if (isValidMove(i,j,ni,nj,player)) {
                            normal.add(squareNotation(i,j)+":"+squareNotation(ni,nj));
                        }
                        int ji = i + 2*di, jj = j + 2*dj;
                        if (isValidJump(i,j,ji,jj,player)) {
                            jump.add(squareNotation(i,j)+":"+squareNotation(ji,jj));
                        }
                    }
                }
            }
        }
        return jump.isEmpty() ? normal : jump;
    }

    private boolean simulateRandomGame(char currentPlayer) {
        while (!checkGameOver()) {
            List<String> moves = getAllValidMoves(currentPlayer);
            if (moves.isEmpty()) {
                return (currentPlayer != playerStone);
            }
            String rand = moves.get(new Random().nextInt(moves.size()));
            makeMove(rand, currentPlayer);
            currentPlayer = (currentPlayer=='w') ? 'b' : 'w';
        }
        return (currentPlayer != playerStone);
    }

    private char[][] copyBoard() {
        char[][] cpy = new char[BOARD_SIZE][BOARD_SIZE];
        for (int i=0;i<BOARD_SIZE;i++) {
            System.arraycopy(board[i], 0, cpy[i], 0, BOARD_SIZE);
        }
        return cpy;
    }

    private void restoreBoard(char[][] cpy) {
        for (int i=0;i<BOARD_SIZE;i++) {
            System.arraycopy(cpy[i], 0, board[i], 0, BOARD_SIZE);
        }
    }

    private boolean makeMove(String move, char player) {
        String[] squares = move.split(":");
        if (squares.length<2) return false;

        for (int idx=0; idx<squares.length-1; idx++) {
            int[] from = parseSquare(squares[idx]);
            int[] to   = parseSquare(squares[idx+1]);
            int sr=from[0], sc=from[1], er=to[0], ec=to[1];
            int rd = Math.abs(sr-er), cd = Math.abs(sc-ec);

            if (rd==1 && cd==1) {
                if (!isValidMove(sr,sc,er,ec,player)) return false;
                updateBoard(sr,sc,er,ec);
                checkKing(er,ec,player);
            } else if (rd==2 && cd==2) {
                if (!isValidJump(sr,sc,er,ec,player)) return false;
                board[(sr+er)/2][(sc+ec)/2] = '.';
                updateBoard(sr,sc,er,ec);
                checkKing(er,ec,player);
            } else {
                return false;
            }
        }
        return true;
    }

    private void updateBoard(int sr, int sc, int er, int ec) {
        board[er][ec] = board[sr][sc];
        board[sr][sc] = '.';
    }

    private boolean isValidMove(int sr, int sc, int er, int ec, char player) {
        if (!inBounds(sr, sc, er, ec)) return false;
        if (board[er][ec] != '.') return false;
        char piece = board[sr][sc];
        if (Character.toLowerCase(piece) != player) return false;
        if (Math.abs(sr-er)!=1 || Math.abs(sc-ec)!=1) return false;
        return true;
    }

    private boolean isValidJump(int sr, int sc, int er, int ec, char player) {
        if (!inBounds(sr, sc, er, ec)) return false;
        if (board[er][ec] != '.') return false;
        char piece = board[sr][sc];
        if (Character.toLowerCase(piece) != player) return false;
        int mr=(sr+er)/2, mc=(sc+ec)/2;
        char mid = board[mr][mc];
        if (mid=='.' || Character.toLowerCase(mid)==player) return false;
        if (Math.abs(sr-er)!=2 || Math.abs(sc-ec)!=2) return false;
        return true;
    }

    private boolean inBounds(int sr, int sc, int er, int ec) {
        return (sr>=0 && sr<BOARD_SIZE &&
                sc>=0 && sc<BOARD_SIZE &&
                er>=0 && er<BOARD_SIZE &&
                ec>=0 && ec<BOARD_SIZE);
    }

    private void checkKing(int row, int col, char player) {
        if ((player=='w' && row==0) || (player=='b' && row==BOARD_SIZE-1)) {
            board[row][col] = Character.toUpperCase(player);
        }
    }

    private String squareNotation(int r,int c) {
        return ""+(char)('a'+c)+(8-r);
    }

    private int[] parseSquare(String sq) {
        int col = sq.charAt(0)-'a';
        int row = 8 - Character.getNumericValue(sq.charAt(1));
        return new int[]{row,col};
    }

    private boolean checkGameOver() {
        boolean wExists=false, bExists=false;
        for (int i=0; i<BOARD_SIZE; i++) {
            for (int j=0; j<BOARD_SIZE; j++) {
                char c = Character.toLowerCase(board[i][j]);
                if (c=='w') wExists=true;
                if (c=='b') bExists=true;
            }
        }
        return !(wExists && bExists);
    }

    // ------------------------------------------------------------------------
    // Board / Graphics
    // ------------------------------------------------------------------------
    private void updateLastMoveSquares(String move) {
        String[] squares = move.split(":");
        if (squares.length<2) {
            lastFromRow=-1; lastFromCol=-1;
            lastToRow=-1;   lastToCol=-1;
            return;
        }
        int[] from = parseSquare(squares[0]);
        int[] to   = parseSquare(squares[squares.length-1]);
        lastFromRow= from[0];
        lastFromCol= from[1];
        lastToRow  = to[0];
        lastToCol  = to[1];
    }

    private void printBoard(){
        System.out.println("  a b c d e f g h");
        for (int i=0; i<BOARD_SIZE; i++){
            System.out.print((8-i)+" ");
            for (char cell: board[i]){
                System.out.print(cell + " ");
            }
            System.out.println((8-i));
        }
        System.out.println("  a b c d e f g h");
    }

    private void displayLastMove(){
        if(moveHistory.isEmpty()){
            System.out.println("No last move to display.");
            return;
        }
        String last = moveHistory.get(moveHistory.size()-1);
        String[] squares = last.split(":");
        if(squares.length<2){
            System.out.println("Invalid last move format!");
            return;
        }
        System.out.println("Last move from ("+squares[0]+") to ("+squares[squares.length-1]+")");
    }

    private void drawBoard(int fromRow, int fromCol, int toRow, int toCol) {
        CheckersDrawer drawer = new CheckersDrawer();
        drawer.drawBoardState(turtle, board, fromRow, fromCol, toRow, toCol);
    }

    private class CheckersDrawer {
        private final int SQUARE_SIZE = 50;
        private final int COLOR_LIGHT = 0xF0D9B5; 
        private final int COLOR_DARK  = 0xB58863; 
        private final int COLOR_SKY   = 0x87CEEB;
        private final int COLOR_BLACK = 0x000000; 
        private final int COLOR_WHITE = 0xDCDCDC; 
        private final int COLOR_RED   = 0xFF0000; 
        private final int COLOR_BLUE  = 0x0000FF; 

        void drawBoardState(Turtle turtle, char[][] board,
                            int fromRow, int fromCol,
                            int toRow,   int toCol) 
        {
            turtle.reset();
            int canvasW = turtle.getCanvasWidth();
            int canvasH = turtle.getCanvasHeight();
            int sqSize = Math.min(canvasW, canvasH) / BOARD_SIZE;
            
            // squares
            for (int r=0; r<8; r++){
                for (int c=0; c<8; c++){
                    int x = c*sqSize;
                    int y = r*sqSize;
                    boolean dark = ((r+c)%2==1);
                    int color = (dark ? COLOR_DARK : COLOR_LIGHT);
                    turtle.fillRect(x, y, sqSize, sqSize, color);
                }
            }

            // highlight squares
            if (validSquare(fromRow, fromCol)) {
                turtle.fillRect(fromCol*sqSize, fromRow*sqSize,
                                sqSize, sqSize, COLOR_SKY);
            }
            if (validSquare(toRow, toCol)) {
                turtle.fillRect(toCol*sqSize, toRow*sqSize,
                                sqSize, sqSize, COLOR_SKY);
            }

            // small delay
            try {
                Thread.sleep(3000);
            } catch (InterruptedException e) {
                e.printStackTrace();
            }

            // draw pieces
            for (int r=0; r<8; r++){
                for (int c=0; c<8; c++){
                    char piece = board[r][c];
                    if (piece=='.' || piece==' ') continue;
                    double cx = c*sqSize + (sqSize/2.0);
                    double cy = r*sqSize + (sqSize/2.0);
                    double radius = (sqSize/2.0) - 5;

                    int pColor;
                    switch(piece){
                        case 'b': pColor=COLOR_BLACK;  break;
                        case 'B': pColor=COLOR_RED;    break;
                        case 'w': pColor=COLOR_WHITE;  break;
                        case 'W': pColor=COLOR_BLUE;   break;
                        default:  pColor=COLOR_BLACK;  break;
                    }
                    turtle.fillCircle(cx, cy, radius, pColor);
                }
            }
        }

        boolean validSquare(int r, int c){
            return (r>=0 && r<8 && c>=0 && c<8);
        }
    }

    // ------------------------------------------------------------------------
    // Prompt Helpers
    // ------------------------------------------------------------------------
    private String promptInput(String msg){
        System.out.print(msg);
        return new Scanner(System.in).nextLine();
    }

    private boolean promptYesNo(String msg) {
        System.out.print(msg);
        Scanner scanner = new Scanner(System.in);
        String input;
        do {
            input = scanner.nextLine().trim().toUpperCase();
        } while (!input.equals("Y") && !input.equals("N"));
        return input.equals("Y");
    }
    

    private int promptInt(String msg){
        System.out.print(msg);
        Scanner sc = new Scanner(System.in);
        while(!sc.hasNextInt()){
            System.out.println("Invalid input, please enter a number.");
            sc.next();
        }
        return sc.nextInt();
    }
}

Clerk.markdown(
    Text.fillOut(
"""
# Dame-Spiel

Die geplante Anwendung ist ein strategisches Spiel, das auf einem klassischen 8x8-Spielbrett basiert. Es soll Spieler dazu ermutigen, strategisches Denken zu entwickeln,
zukünftige Züge zu planen, mögliche Konsequenzen zu analysieren und ihre Strategie
kontinuierlich anzupassen, um den Gegner zu schlagen. Wesentliche Fähigkeiten wie
das Erkennen von Mustern und das Treffen fundierter Entscheidungen werden dabei
trainiert.

Im vorliegenden Code handelt es sich um eine umfassende Java-Klasse namens CheckersGame, die ein Dame- (Checkers-)Spiel mit einem 8×8-Spielfeld sowohl gegen einen menschlichen Gegner als auch gegen eine KI ermöglicht. 
Die Klasse ist dabei so aufgebaut, dass sie verschiedene Aspekte des Spiels wie Spielerverwaltung, Spielbrett-Initialisierung, KI-Zug-Logik, Speichern und Laden des Spielstands sowie eine grafische Ausgabe über eine Turtle-Oberfläche abdeckt.

```java
${ public class CheckersGame {

    private final int BOARD_SIZE = 8;
    private char[][] board = new char[BOARD_SIZE][BOARD_SIZE];
    private List<String> moveHistory = new ArrayList<>();
    private Map<String, Integer> rankingTable = new HashMap<>();     // Ranking "points"
    private Map<String, int[]> playerStats = new HashMap<>();     // PlayerStats: each player's [wins, losses]
    // For multi-player modes
    private String playerName;       
    private char playerStone;        
    private boolean vsAI;             
    private String secondPlayerName; 
    private char secondPlayerStone;  
    private boolean aiStarts;
    private DifficultyLevel aiDifficulty;
    private Turtle turtle;
    // Last move highlight
    private int lastFromRow = -1, lastFromCol = -1;
    private int lastToRow   = -1, lastToCol   = -1;

    enum DifficultyLevel { WEAK, MEDIUM, STRONG }

    public CheckersGame() {
        // Create an 800x800 pixel Turtle canvas
        turtle = new Turtle(800, 800);
        loadPlayersFromFile();         // 1) Load all players (names, wins, losses, points) from players_list.txt

    }

    public void runGame() {
        if (promptLoadGame()) {
            startGameLoop();
        } else {
            setupGame();
            startGameLoop();
        }
    }}
```
"""));

Clerk.markdown(
    Text.fillOut(
"""
## Initialisiereung 

Die Methode `promptLoadGame()` entscheidet, ob ein gespeichertes Spiel geladen werden soll: Sie fragt den Benutzer per Konsole, ob ein vorhandener Spielstand wiederhergestellt werden soll, und versucht anschließend, diesen aus einer Datei einzulesen. Nur wenn der Benutzer zustimmt und das Laden erfolgreich ist, gibt die Methode `true` zurück.

Die Methode  `setupGame()` bereitet ein neues Spiel vor: Zunächst wird per Eingabe abgefragt, ob gegen die KI oder gegen einen menschlichen Mitspieler gespielt werden soll. Daraufhin werden Spielername, gewünschte Farbe (Schwarz oder Weiß) und – im Falle eines KI-Spiels – der Schwierigkeitsgrad sowie die Startreihenfolge festgelegt. Bei einem 2-Spieler-Modus wird zusätzlich der Name des zweiten Spielers erfasst. Abschließend wird das Spielbrett in einer Standard-Checkers-Aufstellung initialisiert, sodass das Spiel beginnen kann.


```java
${private boolean promptLoadGame() {
    return promptYesNo("Do you want to load a saved game? (Y/N): ") && loadGame();
}
private void setupGame() {
    int mode = promptInt("Choose game mode (1 = vs AI, 2 = another player): ");
    // Flush leftover newline from promptInt
    new Scanner(System.in).nextLine();
    vsAI = (mode == 1);
    // Player #1
    playerName = promptInput("Enter Player #1 name: ");
    ensurePlayerExistsInAll(playerName);
    
    // Let Player #1 choose color
    playerStone = promptInput("Select your stones (B/W): ").equalsIgnoreCase("B") ? 'b' : 'w';

    if (vsAI) {
        int diff = promptInt("Select AI difficulty level (1 = WEAK, 2 = MEDIUM, 3 = STRONG): ");
        aiDifficulty = DifficultyLevel.values()[Math.max(0, Math.min(diff - 1, 2))];
        aiStarts = promptYesNo("Does AI start first? (Y/N): ");
    } else {
        // 2-Player mode
        secondPlayerName = promptInput("Enter Player #2 name: ");
        ensurePlayerExistsInAll(secondPlayerName);

        secondPlayerStone = (playerStone == 'b') ? 'w' : 'b';
        System.out.println("Player #2 (" + secondPlayerName + ") is using " + secondPlayerStone + " stones.");
    }

    initializeBoard();
}
```
"""));

Clerk.markdown(
    Text.fillOut(
"""
## Szenario 1: [KI-gestützte Erzeugung des Spielfelds]


Dieses Programm bietet die Möglichkeit, ein Damespiel gegen eine andre "Player" oder „ KI“ zu spielen, bei der 
der Schwierigkeitsgrad individuell vom Spieler ausgewählt werden kann.Es stehen drei 
Schwierigkeitsstufen zur Auswahl: `Schwach:weak`, `Mittel:Medium` und `Stark:Strong`. Um die KI-Logik zu verdeutlichen, sei erwähnt, dass beim STRONG-Modus die Methode `aiMonteCarloMove(char aiPlayer)` in einer Art Monte-Carlo-Verfahren jeden gültigen Zug testweise auf einem kopierten Spielfeld ausführt und den weiteren Spielverlauf mehrfach zufällig simuliert `(simulateRandomGame)`. 
Die jeweilige Gewinnrate pro Zug entscheidet darüber, welcher Zug bevorzugt wird. Ein ähnliches Verfahren wendet `aiMonteCarloHint(char playerStone)` an, liefert jedoch nur einen Hinweis für den menschlichen Spieler und führt den Zug nicht tatsächlich aus. Bei WEAK und MEDIUM verzichtet der Code auf umfangreiche Simulationen und wählt einfach einen zufälligen gültigen Zug

```java
private String aiMonteCarloMove(char aiPlayer) {
        System.out.println("Generating AI move using Monte Carlo...");
        List<String> possible = getAllValidMoves(aiPlayer);
        if (possible.isEmpty()) return "";

        System.out.println("Possible AI moves: " + possible);

        Map<String,Integer> moveWins = new HashMap<>();
        Map<String,Integer> moveSims = new HashMap<>();

        for (String m : possible) {
            moveWins.put(m, 0);
            moveSims.put(m, 0);

            for (int i = 0; i < 20; i++) {
                char[][] backup = copyBoard();
                if (!makeMove(m, aiPlayer)) continue;
                boolean aiWins = simulateRandomGame(aiPlayer);
                if (aiWins) moveWins.put(m, moveWins.get(m) + 1);
                moveSims.put(m, moveSims.get(m) + 1);
                restoreBoard(backup);
            }
        }

        String best = null;
        double bestRate = -1;
        for (String m : possible) {
            int sims = moveSims.get(m);
            if (sims > 0) {
                double rate = (double) moveWins.get(m) / sims;
                if (rate > bestRate) {
                    bestRate = rate;
                    best = m;
                }
            }
        }
        if (best == null) {
            System.out.println("No best move from simulations. Random fallback.");
            Random r = new Random();
            best = possible.get(r.nextInt(possible.size()));
        }
        System.out.println("AI selected move: " + best);
        return best;
    }
```
"""));

Clerk.markdown(
    Text.fillOut(
"""
## Szenario 2 : Best Move

Die Best Move-Methode in meinem Checkers-Spiel bietet eine wertvolle Unterstützung für die Spieler, indem sie strategische Empfehlungen basierend auf der aktuellen Spielsituation und der festgelegten KI-Schwierigkeit gibt. 
Durch die Integration dieser Funktion können Spieler ihre Fähigkeiten verbessern und das Spielerlebnis insgesamt bereichern.

In meinem Code gibt es zwei Hauptmethoden, die mit der Best Move-Funktionalität zusammenhängen:

> `getHintMove(char currentPlayerStone)`

> `aiMonteCarloHint(char playerStone)`.

Diese Methode `getHintMove-Methode` bietet eine "beste Zug"-Empfehlung basierend auf dem aktuellen Spielstand und der Schwierigkeit der KI. Je nach Schwierigkeitsgrad (`WEAK, MEDIUM, STRONG`) wird entweder ein zufälliger gültiger Zug vorgeschlagen oder eine Monte-Carlo-Simulation verwendet, um den optimalen Zug zu bestimmen
 ```java
    private String getHintMove(char currentPlayerStone) {
        if (aiDifficulty == DifficultyLevel.STRONG) {
            return aiMonteCarloHint(currentPlayerStone);
        } else {
            // WEAK or MEDIUM => pick a random valid move as a suggestion
            List<String> moves = getAllValidMoves(currentPlayerStone);
            if (moves.isEmpty()) return "No moves available";
            return moves.get(new Random().nextInt(moves.size()));
        }
    }
 ```	
Diese Methode `aiMonteCarloHint(char playerStone)` ist eine spezialisierte Version der Monte-Carlo-Methode, die für die Best Move-Funktion verwendet wird. Sie simuliert mehrere Spielverläufe für jeden möglichen Zug und bewertet die Erfolgsrate, um den besten Zug zu bestimmen.


```java 
    private String aiMonteCarloHint(char playerStone) {
        List<String> possible = getAllValidMoves(playerStone);
        if (possible.isEmpty()) {
            return "No moves available";
        }
        Map<String,Integer> moveWins = new HashMap<>();
        Map<String,Integer> moveSims = new HashMap<>();

        for (String m : possible) {
            moveWins.put(m, 0);
            moveSims.put(m, 0);

            // Do a short simulation  for "best" hint
            for (int i = 0; i < 15; i++) {
                char[][] backup = copyBoard();
                if (!makeMove(m, playerStone)) continue;
                boolean userWins = simulateRandomGame(playerStone);
                if (userWins) moveWins.put(m, moveWins.get(m) + 1);
                moveSims.put(m, moveSims.get(m) + 1);
                restoreBoard(backup);
            }
        }

        String best = null;
        double bestRate = -1;
        for (String m : possible) {
            int sims = moveSims.get(m);
            if (sims > 0) {
                double rate = (double) moveWins.get(m) / sims;
                if (rate > bestRate) {
                    bestRate = rate;
                    best = m;
                }
            }
        }
        if (best == null) {
            // fallback
            Random r = new Random();
            best = possible.get(r.nextInt(possible.size()));
        }
        return best;
    }
```	
 """));


Clerk.markdown(
    Text.fillOut(
"""
## Szenario 3 : Last Move:



Die Methode "Last Move" dient dazu, den letzten Zug, der im Spiel Dame gemacht wurde, sowohl in der Konsole anzuzeigen als auch visuell auf dem Spielbrett hervorzuheben. 
Dies hilft den Spielern, sich besser an die letzten Aktionen zu erinnern und den Spielverlauf klarer zu verfolgen

In mein Code habe ich zwei method verwendet, um Last-Move zu implementieren:

Die Methode `updateLastMoveSquares(String move)` aktualisiert die Positionen des letzten Zuges basierend auf dem eingegebenen Zug-String

>`updateLastMoveSquares(String move)`.

>`displayLastMove()`.

```java	
private void updateLastMoveSquares(String move) {
    String[] squares = move.split(":");
    if (squares.length < 2) {
        lastFromRow = -1; lastFromCol = -1;
        lastToRow = -1;   lastToCol = -1;
        return;
    }
    int[] from = parseSquare(squares[0]);
    int[] to   = parseSquare(squares[squares.length - 1]);
    lastFromRow = from[0];
    lastFromCol = from[1];
    lastToRow   = to[0];
    lastToCol   = to[1];
}

```
Diese Methode `displayLastMove()` gibt den letzten Zug in der Konsole aus, auch visuell auf dem Spielbrett hervorzuheben.

```java
private void displayLastMove(){
    if(moveHistory.isEmpty()){
        System.out.println("No last move to display.");
        return;
    }
    String last = moveHistory.get(moveHistory.size()-1);
    String[] squares = last.split(":");
    if(squares.length<2){
        System.out.println("Invalid last move format!");
        return;
    }
    System.out.println("Last move from ("+squares[0]+") to ("+squares[squares.length-1]+")");
}

```

"""));

Clerk.markdown(
    Text.fillOut(
"""
##  Szenario 4: Ranking Tabelle

Die Ranking-Tabelle in meinem Dame-Spiel bietet eine strukturierte Möglichkeit, die Leistungen der Spieler zu verfolgen und zu vergleichen. 
Durch die Verwendung von HashMap-Datenstrukturen für die Speicherung von Spielerstatistiken und Gesamtpunktzahlen sowie durch die Implementierung von Methoden zur Verwaltung, Speicherung und Anzeige dieser Daten, wird eine effektive und benutzerfreundliche Ranking-Funktionalität gewährleistet

Un die Ranking-Tabelle zu implementieren, habe ich folgende Methoden verwendet:

1. `ensurePlayerExistsInAll(String name)` : Diese Methode stellt sicher, dass ein Spieler in allen relevanten Datenstrukturen vorhanden ist, indem er ihn gegebenenfalls hinzufügt.

2. `incrementWinsFor(String name)` und `incrementLossesFor(String name)` : Diese Methoden erhöhen die Anzahl der Siege bzw. Nieder

3. updateRankingTable(String winnerName) : Diese Methode aktualisiert die Punktzahl in der Ranking-Tabelle basierend auf dem Gewinner des Spiels. ( WEAK: +1 Punkt, MEDIUM: +2 Punkte, STRONG: +3 Punkte)

4. ensureUniqueName(String proposedName): Diese Methode überprüft, ob ein Spielername bereits in der Spielerliste vorhanden ist, und fordert gegebenenfalls eine eindeutige Eingabe vom Benutzer.

5. displayRankingTable(): Diese Methode gibt die aktuelle Ranking-Tabelle in der Konsole aus, sortiert nach den Gesamtpunktzahlen der Spieler.
```java	
private void displayRankingTable() {
    System.out.println("Ranking Table:");
    // Sortiere nach Punktzahl absteigend
    rankingTable.entrySet()
        .stream()
        .sorted(Map.Entry.<String,Integer>comparingByValue().reversed())
        .forEach(entry -> {
            String name = entry.getKey();
            int rankingPoints = entry.getValue(); 
            int[] stats = playerStats.getOrDefault(name, new int[]{0,0});
            int w = stats[0];
            int l = stats[1];

            System.out.println(name + ": " 
                               + rankingPoints + " points (W=" + w 
                               + ", L=" + l + ")");
        });
}

```

6. Die Methoden `savePlayersToFile() und loadPlayersFromFile()` spielen eine zentrale Rolle bei der Verwaltung der Spielerstatistiken in meinem Dame-Spiel. Sie sorgen dafür, dass die Leistungen der Spieler wie Siege, Niederlagen und Punkte über verschiedene Spielsitzungen hinweg erhalten bleiben und konsistent verwaltet werden. Durch die Verwendung von `HashMap`-Datenstrukturen und sorgfältigen Dateioperationen bieten diese Methoden eine robuste und erweiterbare Grundlage für die Verwaltung der Spielerinformationen.

```java	
private void savePlayersToFile() {
    // Kombiniere alle Schlüssel aus beiden Maps
    Set<String> allPlayers = new HashSet<>(playerStats.keySet());
    allPlayers.addAll(rankingTable.keySet());

    try (PrintWriter pw = new PrintWriter(new FileWriter("players_list.txt", false))) {
        // Jede Zeile: "Name Siege Niederlagen Punkte"
        for (String nm: allPlayers) {
            int[] stats = playerStats.getOrDefault(nm, new int[]{0,0});
            int wins = stats[0];
            int losses = stats[1];
            int points = rankingTable.getOrDefault(nm, 0);
            pw.println(nm + " " + wins + " " + losses + " " + points);
        }
        System.out.println("Players successfully saved to players_list.txt");
    } catch (IOException e) {
        System.out.println("Error saving players_list.txt: " + e.getMessage());
    }
}

```

```java	
private void loadPlayersFromFile() {
    File f = new File("players_list.txt");
    if (!f.exists()) {
        return; // noch keine Datei vorhanden
    }
    try (BufferedReader br = new BufferedReader(new FileReader(f))) {
        String line;
        while ((line = br.readLine()) != null) {
            String[] parts = line.split("\\s+");
            if (parts.length < 4) {
                System.out.println("Skipping invalid line in players_list.txt: " + line);
                continue;
            }
            String nm = parts[0];
            int w = 0, l = 0, pts = 0;
            try {
                w = Integer.parseInt(parts[1]);
                l = Integer.parseInt(parts[2]);
                pts = Integer.parseInt(parts[3]);
            } catch(NumberFormatException ex) {
                System.out.println("Skipping invalid line in players_list.txt: " + line);
                continue;
            }
            playerStats.put(nm, new int[]{w, l});
            rankingTable.put(nm, pts);
        }
    } catch (IOException e) {
        System.out.println("Error loading players_list.txt: " + e.getMessage());
    }
}

```
### Beispiel für die Ranking-Tabelle:

```java

Youssef 5 2 10
Trump 4 3 8
Mark 2 3 5

```

"""
));
       

Clerk.markdown(
    Text.fillOut(
"""

##  Szenario 5 : Speicherung des Spiels:

Die `saveGame()`-Methode ist ein wesentlicher Bestandteil meines Dame-Spiels, da sie sicherstellt, dass der aktuelle Spielzustand zuverlässig gespeichert wird. Durch eine klare Struktur und sorgfältige Fehlerbehandlung gewährleistet diese Methode, dass Spieler ihr Spiel jederzeit speichern und später nahtlos fortsetzen können. Indem du die unten genannten Best Practices befolgst, kannst du die Robustheit und Benutzerfreundlichkeit deines Speichersystems weiter verbessern

Die `saveGame()`-Methode speichert den gesamten aktuellen Spielzustand in einer Datei namens `checkers_save.txt`. Dadurch kannst du das Spiel später wieder laden und fortsetzen, ohne von vorne beginnen zu müssen.

```java	
private void saveGame() {
    try (PrintWriter w = new PrintWriter(new FileWriter("checkers_save.txt"))) {
        // 1) Player #1 Name
        w.println(playerName);
        // 2) Player #1 Stein
        w.println(playerStone);
        // 3) vsAI (true/false)
        w.println(vsAI);
        // 4) secondPlayerName bzw. Platzhalter, falls vsAI
        if (vsAI) {
            w.println("N/A"); // kein zweiter Spielername
        } else {
            w.println(secondPlayerName);
        }
        // 5) secondPlayerStone bzw. Platzhalter, falls vsAI
        if (vsAI) {
            w.println("N/A");
        } else {
            w.println(secondPlayerStone);
        }
        // 6) AI-Difficulty
        w.println(aiDifficulty);
        // 7) AI startet zuerst (true/false)
        w.println(aiStarts);
        // 8) Board-Zeilen
        for (char[] row : board) {
            w.println(new String(row));
        }
        // 9) Move-History
        for (String mh : moveHistory) {
            w.println(mh);
        }
        System.out.println("Game saved successfully to checkers_save.txt");
    } catch (IOException e) {
        System.out.println("Error saving game: " + e.getMessage());
    }
}
````

### Beispiel für den gespeicherten Spielstand:

```java	
Youssef
w
true
STRONG
false
b.b.b.b.
.b.b.b.b
b.b.b.b.
........
.w.w.w.w
.w.w.w.w
w.w.w.w.
.w.w.w.w
c3:b4
d6:c5

```

Nach der Verwendung der Methode `saveGame`, kann man das Spiel mit der Methode `loadGame()` fortsetzen. Diese Methode stellt den gespeicherten Spielstand wieder her, sodass du das Spiel nahtlos von diesem Punkt aus weiterführen kannst.
Die loadGame()-Methode dient dazu, den gespeicherten Spielzustand aus der Datei checkers_save.txt zu laden. Dadurch kann der Spieler ein zuvor gespeichertes Spiel fortsetzen, ohne von vorne beginnen zu müssen. Die Methode stellt sicher, dass alle relevanten Informationen wie Spielerinformationen, Spielmodus, Brettzustand und Zughistorie korrekt wiederhergestellt werden.

```java	
private boolean loadGame() {
    File saveFile = new File("checkers_save.txt");
    if (!saveFile.exists()) {
        System.out.println("I didn't find any file.");
        return false;
    }

    try (BufferedReader r = new BufferedReader(new FileReader(saveFile))) {
        // 1) Player #1 Name
        String line = r.readLine();
        if (line == null) throw new IOException("Missing Player #1 Name");
        playerName = line.trim();

        // 2) Player #1 Stein
        line = r.readLine();
        if (line == null || line.length() < 1) throw new IOException("Missing Player #1 Stone");
        playerStone = line.charAt(0);

        // 3) vsAI (true/false)
        line = r.readLine();
        if (line == null) throw new IOException("Missing vsAI flag");
        vsAI = Boolean.parseBoolean(line.trim());

        // 4) secondPlayerName (oder "N/A" falls vsAI)
        line = r.readLine();
        if (line == null) throw new IOException("Missing Player #2 Name");
        if (!"N/A".equalsIgnoreCase(line.trim())) {
            secondPlayerName = line.trim();
        } else {
            secondPlayerName = null; // Kein zweiter Spieler
        }

        // 5) secondPlayerStone (oder "N/A" falls vsAI)
        line = r.readLine();
        if (line == null) throw new IOException("Missing Player #2 Stone");
        if (!"N/A".equalsIgnoreCase(line.trim())) {
            secondPlayerStone = line.charAt(0);
        } else {
            secondPlayerStone = '\0'; // Kein zweiter Spieler
        }

        // 6) AI-Difficulty
        line = r.readLine();
        if (line == null || line.trim().isEmpty()) {
                 System.out.println("AI Difficulty not found in save file. Defaulting to WEAK.");
    aiDifficulty = DifficultyLevel.WEAK;
        } else {
            try {
                aiDifficulty = DifficultyLevel.valueOf(line.trim().toUpperCase());
            } catch (IllegalArgumentException e) {
                System.out.println("Invalid AI Difficulty in save file: " + line.trim() + ". Defaulting to WEAK.");
                aiDifficulty = DifficultyLevel.WEAK;
            }
        }

        // 7) AI startet zuerst (true/false)
        line = r.readLine();
        if (line == null) throw new IOException("Missing AI Starts Flag");
        aiStarts = Boolean.parseBoolean(line.trim());

        // 8) Board-Zeilen
        for (int i = 0; i < BOARD_SIZE; i++) {
            line = r.readLine();
            if (line == null || line.length() < BOARD_SIZE) {
                throw new IOException("Missing or incomplete board row at line " + (8 + i));
            }
            board[i] = line.substring(0, BOARD_SIZE).toCharArray();
        }

        // 9) Move-History
        moveHistory.clear();
        while ((line = r.readLine()) != null) {
            if (!line.trim().isEmpty()) {
                moveHistory.add(line.trim());
            }
        }

        System.out.println("Game successfully loaded from checkers_save.txt");
        return true;

    } catch (IllegalArgumentException e) {
        System.out.println("Error loading game: Invalid enum value - " + e.getMessage());
        return false;
    } catch (IOException e) {
        System.out.println("Error loading game: " + e.getMessage());
        return false;
    }
}
```


"""
));

Clerk.markdown(
    Text.fillOut(
"""
## Beispiel von Game: 

### Gegen KI:
```java	
jshell> /o lvp.java

jshell> Clerk.view()
Open http://localhost:50001 in your browser
$64 ==> LiveView@51b279c9

jshell> /o DokuDame.java

jshell> CheckersGame game = new CheckersGame();
game ==> CheckersGame@33cb5951

jshell> game.runGame();
Do you want to load a saved game? (Y/N): N
Choose game mode (1 = vs AI, 2 = another player): 1
Enter Player #1 name: Youssef
Select your stones (B/W): W
Select AI difficulty level (1 = WEAK, 2 = MEDIUM, 3 = STRONG): 3
Does AI start first? (Y/N): Y
Game started vs AI with difficulty: strong
  a b c d e f g h
8   b   b   b   b 8
7 b   b   b   b   7
6   b   b   b   b 6
5 .   .   .   .   5
4   .   .   .   . 4
3 w   w   w   w   3
2   w   w   w   w 2
1 w   w   w   w   1
  a b c d e f g h
AI's turn...
AI's turn...
Generating AI move using Monte Carlo...
Possible AI moves: [b6:a5, b6:c5, d6:c5, d6:e5, f6:e5, f6:g5, h6:g5]
AI selected move: h6:g5
AI played: h6:g5
  a b c d e f g h
8   b   b   b   b 8
7 b   b   b   b   7
6   b   b   b   . 6
5 .   .   .   b   5
4   .   .   .   . 4
3 w   w   w   w   3
2   w   w   w   w 2
1 w   w   w   w   1
  a b c d e f g h
Game saved successfully to checkers_save.txt
  a b c d e f g h
8   b   b   b   b 8
7 b   b   b   b   7
6   b   b   b   . 6
5 .   .   .   b   5
4   .   .   .   . 4
3 w   w   w   w   3
2   w   w   w   w 2
1 w   w   w   w   1
  a b c d e f g h
Youssef's turn!
Youssef's turn! Enter a move (e.g. c3:b4), 'save', 'last', 'ranking', or 'best': save
Game saved successfully to checkers_save.txt
Players successfully saved to players_list.txt
Game saved successfully!
Youssef's turn! Enter a move (e.g. c3:b4), 'save', 'last', 'ranking', or 'best': last
Last move from (h6) to (g5)
Youssef's turn! Enter a move (e.g. c3:b4), 'save', 'last', 'ranking', or 'best': best
Suggested best move is: g3:f4
Youssef's turn! Enter a move (e.g. c3:b4), 'save', 'last', 'ranking', or 'best': save
Game saved successfully to checkers_save.txt
Players successfully saved to players_list.txt
Game saved successfully!
Youssef's turn! Enter a move (e.g. c3:b4), 'save', 'last', 'ranking', or 'best':

```
### Gegen zweiter Spieler:

```java	

jshell> /o lvp.java

jshell> Clerk.view()
Open http://localhost:50001 in your browser
$64 ==> LiveView@51b279c9

jshell> /o DokuDame.java

jshell> CheckersGame game = new CheckersGame();
game ==> CheckersGame@33cb5951

jshell> game.runGame();
Do you want to load a saved game? (Y/N): N
Choose game mode (1 = vs AI, 2 = another player): 2
Enter Player #1 name: Youssef
Select your stones (B/W): W
Enter Player #2 name: Marc
Player #2 (Marc) is using b stones.
Should Youssef start first? (Y/N): N
DEBUG: player1Turn = false
Game started with 2 players: Youssef and Marc
  a b c d e f g h
8   b   b   b   b 8
7 b   b   b   b   7
6   b   b   b   b 6
5 .   .   .   .   5
4   .   .   .   . 4
3 w   w   w   w   3
2   w   w   w   w 2
1 w   w   w   w   1
  a b c d e f g h
Marc's turn!
Marc's turn! Enter a move (e.g. c3:b4), 'save', 'last', 'ranking', or 'best':
```
"""
));
