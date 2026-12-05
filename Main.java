package habalhabaladventure;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.event.ActionListener;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;

public class Main {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame window = new JFrame("Habal-Habal Adventure");
            window.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            window.setResizable(false);

            JPanel menu = new JPanel();
            menu.setLayout(new BoxLayout(menu, BoxLayout.Y_AXIS));
            menu.setBackground(new Color(40, 36, 48));
            menu.setPreferredSize(new Dimension(768, 576));

            JLabel title = new JLabel("Habal-Habal Adventure", SwingConstants.CENTER);
            title.setAlignmentX(JLabel.CENTER_ALIGNMENT);
            title.setForeground(Color.WHITE);
            title.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 38));

            menu.add(Box.createVerticalGlue());
            menu.add(title);
            menu.add(Box.createVerticalStrut(40));
            menu.add(createButton("Play", e -> {
                CityGUI game = new CityGUI();
                window.setContentPane(game);
                window.pack();
                window.setLocationRelativeTo(null);
                game.requestFocusInWindow();
            }));
            menu.add(Box.createVerticalStrut(14));
            menu.add(createButton("Settings", e -> JOptionPane.showMessageDialog(
                    window,
                    "Walk / ride: Arrow keys or WASD\nEnter: Mount nearby / get off the motor\nE: Talk or finish a ride\nF: Accept a booking\nShift: Boost\nMouse wheel or Ctrl + / Ctrl -: Zoom",
                    "Settings",
                    JOptionPane.INFORMATION_MESSAGE
            )));
            menu.add(Box.createVerticalStrut(14));
            menu.add(createButton("Quit", e -> System.exit(0)));
            menu.add(Box.createVerticalGlue());

            window.setContentPane(menu);
            window.pack();
            window.setLocationRelativeTo(null);
            window.setVisible(true);
        });
    }

    private static JButton createButton(String text, ActionListener action) {
        JButton button = new JButton(text);
        button.setAlignmentX(JButton.CENTER_ALIGNMENT);
        button.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 20));
        button.setFocusPainted(false);
        button.setMaximumSize(new Dimension(220, 48));
        button.addActionListener(action);
        return button;
    }
}
