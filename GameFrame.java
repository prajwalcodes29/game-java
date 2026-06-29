import javax.swing.*;
import java.awt.*;

public class GameFrame extends JFrame {
     public GameFrame() {
        setTitle("Galaxy Shooter");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setResizable(false);

        GamePanel gamePanel = new GamePanel();
        JPanel content = new JPanel(new BorderLayout());
        content.add(gamePanel, BorderLayout.CENTER);

        JButton blastButton = new JButton("Blast");
        blastButton.setFocusable(false);
        blastButton.addActionListener(e -> gamePanel.blast());
        content.add(blastButton, BorderLayout.SOUTH);

        setContentPane(content);
        pack();
        setLocationRelativeTo(null);
        setVisible(true);
     }
}
