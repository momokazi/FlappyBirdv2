// Import statements
import java.awt.*;
import javax.swing.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import javax.imageio.ImageIO;
import javax.sound.sampled.*;
import javax.swing.table.DefaultTableModel;

// Main menu class
class MainMenu extends JFrame implements ActionListener {
    // Buttons and background image
    private final JButton play;
    private final JButton highscore;
    private BufferedImage backgroundImg;
    private int difficulty = 5;  // Default difficulty

    // Constructor
    public MainMenu() {
        // Set frame properties
        setTitle("Flappy Bird - Main Menu");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1020, 574);

        // Load background image
        try {
            backgroundImg = ImageIO.read(new File("menu.jpg"));
        } catch (IOException e) {
            e.printStackTrace();
        }

        // Initialize buttons
        play = new JButton("Play");
        highscore = new JButton("High Scores");

        play.setFocusable(false);
        highscore.setFocusable(false);

        // Add action listeners to buttons
        play.addActionListener(this);
        highscore.addActionListener(this);

        // Create inner panel with buttons
        JPanel innerPanel = new JPanel(new GridBagLayout());
        innerPanel.setPreferredSize(new Dimension(510, 600));
        innerPanel.add(play, new GridBagConstraints());
        innerPanel.add(highscore, new GridBagConstraints());
        innerPanel.setOpaque(false);

        // Create custom panel for background image
        JPanel customPanel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (backgroundImg != null) {
                    g.drawImage(backgroundImg, 0, 0, getWidth(), getHeight(), this);
                }
            }
        };

        // Add inner panel to custom panel
        customPanel.add(innerPanel);
        add(customPanel, BorderLayout.CENTER);

        // Set frame properties
        setLocationRelativeTo(null);
        setVisible(true);
    }

    // ActionPerformed method for button clicks
    public void actionPerformed(ActionEvent e) {
        if (e.getSource() == play) {
            String username = JOptionPane.showInputDialog(MainMenu.this, "Enter your username:");
            if (username != null && !username.isEmpty()) {
                selectDifficulty();  // Ask the user to select the difficulty
                FlappyBirdGame game = new FlappyBirdGame(username, difficulty);
                game.setVisible(true);
                dispose();
            } else {
                JOptionPane.showMessageDialog(MainMenu.this, "Invalid username. Please try again.", "Error", JOptionPane.ERROR_MESSAGE);
            }
        } else if (e.getSource() == highscore) {
            String highScores = getScoresDb();
            new scoreTable(highScores);
        }
    }

    // Method to select difficulty level
    private void selectDifficulty() {
        // Use a String array for difficulty choices
        String[] difficulties = {"Easy", "Medium", "Hard"};
        String selectedDifficulty = (String) JOptionPane.showInputDialog(
                this,
                "Select Difficulty",
                "Difficulty",
                JOptionPane.PLAIN_MESSAGE,
                null,
                difficulties,
                "Medium"
        );

        if (selectedDifficulty != null) {
            // Assign the selected difficulty (pipe speed)
            switch (selectedDifficulty) {
                case "Easy":
                    difficulty = 5;  // Set your value for Easy
                    break;
                case "Medium":
                    difficulty = 10;  // Set your value for Medium
                    break;
                case "Hard":
                    difficulty = 15;// Set your value for Hard
                    break;
            }
        }
    }

    // Method to fetch high scores from the database
    private String getScoresDb() {
        StringBuilder highScores = new StringBuilder();
        try {
            Connection connection = DriverManager.getConnection("jdbc:mysql://localhost:3306/flappy_bird", "root", "mominfaraz");
            Statement statement = connection.createStatement();

            String query = "SELECT * FROM score ORDER BY highscore DESC";
            ResultSet resultSet = statement.executeQuery(query);

            while (resultSet.next()) {
                String username = resultSet.getString("username");
                int highscore = resultSet.getInt("highscore");

                highScores.append(username).append(" ").append(highscore).append("\n");
            }

            resultSet.close();
            statement.close();
            connection.close();

        } catch (Exception ex) {
            ex.printStackTrace();
            highScores.append("Error retrieving high scores!");
        }

        return highScores.toString();
    }

    // Main method to start the application
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            MainMenu mainMenu = new MainMenu();
        });
    }
}

// High Scores dialog class
class scoreTable extends JDialog {
    // Table for high scores
    private JTable table;

    // Constructor
    public scoreTable(String highScores) {
        setTitle("High Scores");
        setSize(400, 300);

        // Column names and data for the table
        String[] column = {"Username", "High Score"};
        String[] rows = highScores.split("\n");

        String[][] tableData = new String[rows.length][2];
        for (int i = 0; i < rows.length; i++) {
            String[] cols = rows[i].split(" ");
            tableData[i][0] = cols[0];
            tableData[i][1] = cols[1];
        }

        // Use DefaultTableModel to set the table as non-editable
        DefaultTableModel tableModel = new DefaultTableModel(tableData, column) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        // Create table with the tableModel
        table = new JTable(tableModel);
        table.setPreferredScrollableViewportSize(new Dimension(300, 200));
        table.setFillsViewportHeight(true);

        JScrollPane scrollPane = new JScrollPane(table);
        add(scrollPane);

        // Set dialog properties
        setLocationRelativeTo(null);
        setVisible(true);
    }
}

// Flappy Bird game class
class FlappyBirdGame extends JFrame {
    // Constants for frame dimensions
    public static final int WIDTH = 1000;
    public static final int HEIGHT = 600;

    // Game panel and user details
    public FlappyBirdPanel flappyBirdPanel;
    private String username;
    private int difficulty;

    // Constructor
    public FlappyBirdGame(String username, int difficulty) {
        this.difficulty = difficulty;
        this.username = username;

        // Set frame properties
        setTitle("Flappy Bird");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(WIDTH, HEIGHT);

        // Create game panel
        flappyBirdPanel = new FlappyBirdPanel(username, difficulty);
        add(flappyBirdPanel);

        // gameTimer for game updates
        Timer gameTimer = new Timer(1, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                flappyBirdPanel.gameUpdate();
                flappyBirdPanel.repaint();
            }
        });
        gameTimer.start();

        // Key listener for jumping
        addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_SPACE) {
                    flappyBirdPanel.birdJump();
                }
            }
        });

        // Mouse listener for restarting the game
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (flappyBirdPanel.gameOverCheck() && flappyBirdPanel.restartCheck()) {
                    flappyBirdPanel.restartGame();
                }
            }
        });

        setFocusable(true);
        requestFocus();
    }
}

// Flappy Bird game panel class
class FlappyBirdPanel extends JPanel {
    // Bird and pipe details
    private int birdMovement;
    private int birdSpeed;
    private Timer pipeTimer;
    private boolean jumpCheck;

    // List of pipes, random generator, and images
    private List<Pipe> pipes;
    private Random random;
    private BufferedImage bgImage;
    private BufferedImage birdImage;
    private BufferedImage gameOverImage;

    // Scores and game status
    private int score;
    private int highScore;
    private boolean gameOver;
    private boolean restart;
    private String username;
    private int pipeSpeed;
    private boolean displayExitButtonCheck;

    // Getter methods for game status
    public boolean gameOverCheck() {
        return gameOver;
    }

    public boolean restartCheck() {
        return restart;
    }

    // Setter method for pipe speed
    public void setPipeSpeed(int speed) {
        this.pipeSpeed = speed;
    }

    // Method to add exit button to the panel
    private void addExitButton() {
        if (getComponentCount() == 0) { // Add the button only if it's not already added
            JButton exitButton = new JButton("Exit to Main Menu");
            exitButton.setBounds((FlappyBirdGame.WIDTH - 200) / 2, FlappyBirdGame.HEIGHT / 2 + 150, 200, 30);

            exitButton.addActionListener(new ActionListener() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    returnToMainMenu();
                }
            });

            add(exitButton);
            repaint();
        }
    }

    // Method to determine pipe timer delay based on difficulty
    private int getPipeTimerDelay(int difficulty) {
        switch (difficulty) {
            case 5:  // Easy
                return 1500;
            case 10:  // Medium
                return 900;
            case 15:  // Hard
                return 600;
            default:
                return 1000;  // Default delay if difficulty is not recognized
        }
    }

    // Constructor
    public FlappyBirdPanel(String username, int difficulty) {
        // Initialize bird and pipe details
        this.username = username;
        birdMovement = 300;
        birdSpeed = 0;
        jumpCheck = false;

        // Initialize pipes, random generator, and images
        pipes = new ArrayList<>();
        random = new Random();

        try {
            bgImage = ImageIO.read(new File("background.jpeg"));
            birdImage = ImageIO.read(new File("newBird.png"));
            gameOverImage = ImageIO.read(new File("gameover.png"));
        } catch (IOException e) {
            e.printStackTrace();
        }

        // Create pipe timer
        pipeTimer = new Timer(getPipeTimerDelay(difficulty), new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                generatePipe();
            }
        });
        pipeTimer.start();

        setPipeSpeed(difficulty);

        // Initialize scores and game status
        score = 0;
        highScore = 0;
        gameOver = false;
        restart = false;
    }

    // Method to play sound effects
    private void playSound(String filename) {
        new Thread(() -> {
            try {
                AudioInputStream audioInputStream = AudioSystem.getAudioInputStream(new File(filename).getAbsoluteFile());
                Clip clip = AudioSystem.getClip();
                clip.open(audioInputStream);
                clip.start();
            } catch (UnsupportedAudioFileException | IOException | LineUnavailableException e) {
                e.printStackTrace();
            }
        }).start();
    }

    // Method to make the bird jump
    public void birdJump() {
        birdSpeed = -10;
        playSound("flap.wav");
    }

    // Method to update game logic
    public void gameUpdate() {
        if (!gameOver) {
            // Move the bird vertically based on its current speed
            birdMovement = birdMovement + birdSpeed;

            // Increase the bird's speed due to gravity
            birdSpeed += 1;

            // Ensure the bird stays within the bottom vertical boundary
            if (birdMovement >= FlappyBirdGame.HEIGHT - 50) {
                birdMovement = FlappyBirdGame.HEIGHT - 50;  // Set the bird to the bottom of the screen
                birdSpeed = 0;  // Reset the bird's speed to zero
                jumpCheck = false;  // The bird is not jumping anymore
            }

            // Ensure the bird stays within the top vertical boundary
            if (birdMovement < 0) {
                birdMovement = 0;  // Set the bird to the top of the screen
                birdSpeed = 1;  // Reset the bird's speed to simulate bouncing off the top
            }

            // Move and update the pipes
            movePipes();

            // Check for collisions between the bird and the pipes
            checkCollisions();
        }
    }

    // Method to move pipes
    private void movePipes() {
        for (int i = 0; i < pipes.size(); i++) {
            Pipe pipe = pipes.get(i);
            pipe.x -= pipeSpeed;
        }

        pipes.removeIf(pipe -> pipe.x + pipe.width < 0);

        if (!pipes.isEmpty() && pipes.get(0).x + pipes.get(0).width < 50) {
            pipes.remove(0);
            pipes.remove(0);
            score++;
            if (score > highScore) {
                highScore = score;
            }
        }
    }

    // Method to add pipes
    private void generatePipe() {
        int pipeGap = 200;

        int pipeHeight;
        do {
            // Generate a random height
            pipeHeight = random.nextInt(FlappyBirdGame.HEIGHT - pipeGap - 50);
        } while (pipeHeight < 0);

        Pipe upperPipe = new Pipe(FlappyBirdGame.WIDTH, 0, 50, pipeHeight, true);
        Pipe lowerPipe = new Pipe(FlappyBirdGame.WIDTH, pipeHeight + pipeGap, 50, FlappyBirdGame.HEIGHT - pipeHeight - pipeGap, false);
        pipes.add(upperPipe);
        pipes.add(lowerPipe);
    }

    // Method to check collisions with pipes
    private void checkCollisions() {
        Rectangle birdRectangle = new Rectangle(50, birdMovement, 30, 30);
        for (int i = 0; i < pipes.size(); i++) {
            Pipe pipe = pipes.get(i);
            if (birdRectangle.intersects(pipe)) {
                playSound("hit.wav");
                playSound("gameover.wav");

                gameOver = true;
                restart = true;
                storeScoreInDatabase(username, score);

                displayExitButtonCheck();
                repaint();
            }
        }
    }

    // Method to store the player's score in the database
    private void storeScoreInDatabase(String username, int score) {
        try {
            // Establish a database connection
            Connection connection = DriverManager.getConnection("jdbc:mysql://localhost:3306/flappy_bird", "root", "mominfaraz");
            Statement statement = connection.createStatement();

            // Insert the score into the database
            String insertQuery = "INSERT INTO score (username, highscore) VALUES ('" + username + "', " + score + ")";
            statement.executeUpdate(insertQuery);

            // Close the database resources
            statement.close();
            connection.close();
        } catch (Exception ex) {
            ex.printStackTrace();
            System.out.println("Error storing score in the database!");
        }
    }

    // Method to return to the main menu
    private void returnToMainMenu() {
        // Store the score in the database before returning to the main menu
        storeScoreInDatabase(username, score);

        // Create a new main menu frame and make it visible
        MainMenu menu = new MainMenu();
        menu.setVisible(true);

        // Close the current frame
        JFrame currentFrame = (JFrame) SwingUtilities.getWindowAncestor(this);
        currentFrame.dispose();
    }

    // Method to restart the game
    public void restartGame() {
        // Clear the list of pipes and reset bird details
        pipes.clear();
        birdMovement = 300;
        birdSpeed = 0;
        score = 0;
        gameOver = false;
        restart = false;
        displayExitButtonCheck = false;
        removeAll();
        repaint();
    }

    // Method to display the exit button on game over
    public void displayExitButtonCheck() {
        displayExitButtonCheck = true;
        addExitButton(); // Call this method to actually add the exit button
        repaint();
    }

    // Paint component method for drawing graphics on the panel
    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);

        // Draw background image
        if (bgImage != null) {
            g.drawImage(bgImage, 0, 0, FlappyBirdGame.WIDTH, FlappyBirdGame.HEIGHT, this);
        }

        // Draw bird image
        if (birdImage != null) {
            int birdSize = 50;
            g.drawImage(birdImage, 50, birdMovement, birdSize, birdSize, this);
        }

        // Draw pipes
        for (int i = 0; i < pipes.size(); i++) {
            Pipe pipe = pipes.get(i);
            g.drawImage(pipe.getPipeImage(), pipe.x, pipe.y, pipe.width, pipe.height, this);
        }

        // Draw game over screen if the game is over
        if (gameOver) {
            if (gameOverImage != null) {
                int gameOverWidth = gameOverImage.getWidth();
                int gameOverHeight = gameOverImage.getHeight();
                g.drawImage(gameOverImage, (FlappyBirdGame.WIDTH - gameOverWidth) / 2, (FlappyBirdGame.HEIGHT - gameOverHeight) / 2, this);
            }

            // Draw high score and restart text
            g.setColor(Color.BLACK);
            g.setFont(new Font("Arial", Font.PLAIN, 20));
            String highScoreText = "Score: " + highScore;
            g.drawString(highScoreText, (FlappyBirdGame.WIDTH - g.getFontMetrics().stringWidth(highScoreText)) / 2, FlappyBirdGame.HEIGHT / 2 + 90);

            g.setColor(Color.RED);
            String restartText = "Click to Restart";
            g.drawString(restartText, (FlappyBirdGame.WIDTH - g.getFontMetrics().stringWidth(restartText)) / 2, FlappyBirdGame.HEIGHT / 2 + 120);
        }

        // Display exit button if needed
        if (displayExitButtonCheck) {
            addExitButton();
        } else {
            // Draw current score if the game is still running
            g.setColor(Color.BLACK);
            g.setFont(new Font("Arial", Font.PLAIN, 20));
            String scoreText = "Score: " + score;
            g.drawString(scoreText, 20, 30);
        }
    }
}
// Pipe class for representing pipes in the game
class Pipe extends Rectangle {
    private boolean upperPipe;
    private BufferedImage pipeImage;

    // Getter method for the pipe image
    public BufferedImage getPipeImage() {
        return pipeImage;
    }

    // Constructor for creating a pipe
    public Pipe(int x, int y, int width, int height, boolean upperPipe) {
        super(x, y, width, height);
        this.upperPipe = upperPipe;

        try {
            // Load pipe image based on orientation
            if (upperPipe) {
                pipeImage = ImageIO.read(new File("pipe_down.png"));
            } else {
                pipeImage = ImageIO.read(new File("pipe_up.png"));
            }

            // Resize the image
            int imageHeight;
            if (upperPipe) {
                imageHeight = height;
            } else {
                imageHeight = height * 2;
            }
            pipeImage = resizeImage(pipeImage, width, imageHeight);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    // Method to resize an image
    private BufferedImage resizeImage(BufferedImage originalImage, int targetWidth, int targetHeight) {
        if (targetWidth <= 0 || targetHeight <= 0) {
            throw new IllegalArgumentException("Width and height must be greater than zero");
        }

        BufferedImage resizedImage = new BufferedImage(targetWidth, targetHeight, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = resizedImage.createGraphics();
        g.drawImage(originalImage, 0, 0, targetWidth, targetHeight, null);
        g.dispose();
        return resizedImage;
    }
}