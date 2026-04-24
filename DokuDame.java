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
            aiStarts = promptYesNo("Does AI start first? (Y/N): ");
            player1Turn = !aiStarts;
        } else {
            // Two-player mode setup
            secondPlayerName = promptInput("Enter Player #2 name: ");
            ensurePlayerExistsInAll(secondPlayerName);
            secondPlayerStone = (playerStone == 'b') ? 'w' : 'b';
            System.out.println("Player #2 (" + secondPlayerName + ") is using " + secondPlayerStone + " stones.");
            player1Turn = promptYesNo("Should " + playerName + " start first? (Y/N): ");
            System.out.println("DEBUG: player1Turn = " + player1Turn); // Debugging line
        }
    
        initializeBoard(); 
    }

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
            player1Turn = !player1Turn;
            saveGame(); // Save game state after each turn
        }
    
        System.out.println("Game over!");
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
        w.println(playerName);
        w.println(playerStone);
        w.println(vsAI);

        if (vsAI) {
            w.println("N/A"); // kein zweiter Spielername
        } else {
            w.println(secondPlayerName);
        }
        if (vsAI) {
            w.println("N/A");
        } else {
            w.println(secondPlayerStone);
        }
        w.println(aiDifficulty);
        w.println(aiStarts);
        for (char[] row : board) {
            w.println(new String(row));
        }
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
        String line = r.readLine();
        if (line == null) throw new IOException("Missing Player #1 Name");
        playerName = line.trim();
        line = r.readLine();
        if (line == null || line.length() < 1) throw new IOException("Missing Player #1 Stone");
        playerStone = line.charAt(0);
        line = r.readLine();
        if (line == null) throw new IOException("Missing vsAI flag");
        vsAI = Boolean.parseBoolean(line.trim());
        line = r.readLine();
        if (line == null) throw new IOException("Missing Player #2 Name");
        if (!"N/A".equalsIgnoreCase(line.trim())) {
            secondPlayerName = line.trim();
        } else {
            secondPlayerName = null; // Kein zweiter Spieler
        }
        line = r.readLine();
        if (line == null) throw new IOException("Missing Player #2 Stone");
        if (!"N/A".equalsIgnoreCase(line.trim())) {
            secondPlayerStone = line.charAt(0);
        } else {
            secondPlayerStone = '\0'; // Kein zweiter Spieler
        }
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
        line = r.readLine();
        if (line == null) throw new IOException("Missing AI Starts Flag");
        aiStarts = Boolean.parseBoolean(line.trim());
        for (int i = 0; i < BOARD_SIZE; i++) {
            line = r.readLine();
            if (line == null || line.length() < BOARD_SIZE) {
                throw new IOException("Missing or incomplete board row at line " + (8 + i));
            }
            board[i] = line.substring(0, BOARD_SIZE).toCharArray();
        }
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

