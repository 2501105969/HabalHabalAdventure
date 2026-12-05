
package habalhabaladventure;

import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.AlphaComposite;
import java.awt.Image;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.Timer;

public class CoverPage extends JPanel {

    private Image background;
    private Image playImage;
    private Image settingsImage;

    private JButton playButton;
    private JLabel settingsIcon;

    // Play button position and size
    private int normalX = 100;
    private int normalY = 300;
    private int normalWidth = 150;
    private int normalHeight = 80;

    // Button animation
    private double zoom = 1.0;
    private Timer buttonTimer;

    // Fade animation
    private float opacity = 1.0f;
    private Timer fadeTimer;

    private boolean clicked = false;

    public CoverPage(Runnable playAction) {

        setLayout(null);
        setOpaque(false);
        setPreferredSize(new Dimension(768, 576));

        // Load images
        background = new ImageIcon(
                getClass().getResource("/cover/cover.jpg")
        ).getImage();

        playImage = new ImageIcon(
                getClass().getResource("/cover/play.png")
        ).getImage();

        settingsImage = new ImageIcon(
                getClass().getResource("/cover/settings.png")
        ).getImage();

        // PLAY BUTTON
        playButton = new JButton(
                new ImageIcon(
                        playImage.getScaledInstance(
                                normalWidth,
                                normalHeight,
                                Image.SCALE_SMOOTH
                        )
                )
        );

        playButton.setBounds(
                normalX,
                normalY,
                normalWidth,
                normalHeight
        );

        playButton.setBorderPainted(false);
        playButton.setContentAreaFilled(false);
        playButton.setFocusPainted(false);
        playButton.setRolloverEnabled(false);

        add(playButton);

        // Play button hover animation
        playButton.addMouseListener(new MouseAdapter() {

            @Override
            public void mouseEntered(MouseEvent e) {

                if (!clicked) {
                    animateButton(1.15);
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {

                if (!clicked) {
                    animateButton(1.0);
                }
            }
        });

        // Play button click
        playButton.addActionListener(e -> {

            if (clicked) {
                return;
            }

            clicked = true;

            if (buttonTimer != null) {
                buttonTimer.stop();
            }

            // Start fading the entire cover page
            startFadeOut(playAction);
        });

        // SETTINGS ICON
        settingsIcon = new JLabel(
                new ImageIcon(
                        settingsImage.getScaledInstance(
                                55,
                                55,
                                Image.SCALE_SMOOTH
                        )
                )
        );

        settingsIcon.setBounds(695, 15, 55, 55);

        add(settingsIcon);
    }

    // BUTTON HOVER ANIMATION
    private void animateButton(double target) {

        if (buttonTimer != null && buttonTimer.isRunning()) {
            buttonTimer.stop();
        }

        double startZoom = zoom;
        int totalFrames = 12;
        int[] frame = {0};

        buttonTimer = new Timer(15, e -> {

            frame[0]++;

            double progress = (double) frame[0] / totalFrames;

            zoom = startZoom + (target - startZoom) * progress;

            int newWidth = (int) (normalWidth * zoom);
            int newHeight = (int) (normalHeight * zoom);

            int newX = normalX + (normalWidth - newWidth) / 2;
            int newY = normalY + (normalHeight - newHeight) / 2;

            playButton.setBounds(
                    newX,
                    newY,
                    newWidth,
                    newHeight
            );

            Image scaledPlay = playImage.getScaledInstance(
                    newWidth,
                    newHeight,
                    Image.SCALE_SMOOTH
            );

            playButton.setIcon(new ImageIcon(scaledPlay));

            if (frame[0] >= totalFrames) {
                buttonTimer.stop();
                zoom = target;
            }
        });

        buttonTimer.start();
    }

    // FADE OUT ANIMATION
    private void startFadeOut(Runnable playAction) {

        fadeTimer = new Timer(30, e -> {

            opacity -= 0.04f;

            if (opacity <= 0.0f) {

                opacity = 0.0f;
                fadeTimer.stop();

                repaint();

                // Show the game after the cover disappears
                playAction.run();

            } else {

                repaint();
            }
        });

        fadeTimer.start();
    }

    // DRAW BACKGROUND
    @Override
    protected void paintComponent(Graphics g) {

        super.paintComponent(g);

        g.drawImage(
                background,
                0,
                0,
                getWidth(),
                getHeight(),
                this
        );
    }

    // FADE THE WHOLE COVER PAGE INCLUDING BUTTONS
    @Override
    public void paint(Graphics g) {

        Graphics2D g2 = (Graphics2D) g.create();

        g2.setComposite(
                AlphaComposite.getInstance(
                        AlphaComposite.SRC_OVER,
                        opacity
                )
        );

        super.paint(g2);

        g2.dispose();
    }
}


