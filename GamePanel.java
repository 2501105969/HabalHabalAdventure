
package habalhabaladventure;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;

import javax.swing.ImageIcon;
import javax.swing.JPanel;

import entity.Player;

public class GamePanel extends JPanel implements Runnable {

    // SCREEN SETTINGS
    final int originalTileSize = 16;
    final int scale = 3;

    public final int tileSize = originalTileSize * scale;
    final int maxScreenCol = 16;
    final int maxScreenRow = 12;
    public final int screenWidth = tileSize * maxScreenCol;
    public final int screenHeight = tileSize * maxScreenRow;

    // MAP
    Image mapImage;

    // CAMERA
    int cameraX;
    int cameraY;

    // FPS
    int FPS = 60;

    KeyHandler keyH = new KeyHandler();
    Thread gameThread;
    Player player = new Player(this, keyH);

    // Set player's default position
    int playerX = 100;
    int playerY = 100;
    int playerSpeed = 4;

    public GamePanel() {

        this.setPreferredSize(
                new Dimension(screenWidth, screenHeight)
        );

        this.setBackground(Color.black);
        this.setDoubleBuffered(true);
        this.addKeyListener(keyH);
        this.setFocusable(true);

        // LOAD MAP IMAGE
        java.net.URL mapURL =
                getClass().getResource("/map/level1.jpg");

        if (mapURL != null) {

            mapImage = new ImageIcon(mapURL).getImage();

            System.out.println("MAP IMAGE LOADED!");

        } else {

            System.out.println("ERROR: level1.jpg NOT FOUND!");
        }
    }

    // CAMERA FOLLOWS PLAYER HORIZONTALLY
    public int getCameraX() {

        cameraX = player.x - screenWidth / 2 + tileSize / 2;

        return cameraX;
    }

    // CAMERA FOLLOWS PLAYER VERTICALLY
    public int getCameraY() {

        cameraY = player.y - screenHeight / 2 + tileSize / 2;

        return cameraY;
    }

    public void startGameThread() {

        gameThread = new Thread(this);
        gameThread.start();
    }

    @Override
    public void run() {

        double drawInterval = 1000000000 / FPS;
        double delta = 0;

        long lastTime = System.nanoTime();
        long currentTime;
        long timer = 0;
        int drawCount = 0;

        while (gameThread != null) {

            currentTime = System.nanoTime();

            delta += (currentTime - lastTime) / drawInterval;
            timer += (currentTime - lastTime);

            lastTime = currentTime;

            if (delta >= 1) {

                update();
                repaint();

                delta--;
                drawCount++;
            }

            if (timer >= 1000000000) {

                System.out.println("FPS " + drawCount);

                drawCount = 0;
                timer = 0;
            }
        }
    }

    public void update() {

        player.update();
    }

    @Override
    public void paintComponent(Graphics g) {

        super.paintComponent(g);

        Graphics2D g2 = (Graphics2D) g;

        // GET CAMERA POSITION
        int cameraX = getCameraX();
        int cameraY = getCameraY();

        // DRAW MAP
        if (mapImage != null) {

            g2.drawImage(
                    mapImage,
                    -cameraX,
                    -cameraY,
                    this
            );
        }

        // DRAW PLAYER
        player.draw(g2);

        g2.dispose();
    }
}





