import javax.swing.*;
import java.awt.*;
import java.awt.event.*;

public class SuperAdminDashboard extends JFrame {

    public SuperAdminDashboard() {
        setTitle("Super Admin Dashboard");
        setSize(1000, 650);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        // Background Panel
        JPanel backgroundPanel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2d = (Graphics2D) g;
                GradientPaint gp = new GradientPaint(0, 0, new Color(20, 20, 20), 0, getHeight(), new Color(40, 40, 40));
                g2d.setPaint(gp);
                g2d.fillRect(0, 0, getWidth(), getHeight());
            }
        };
        backgroundPanel.setLayout(new GridBagLayout());
        add(backgroundPanel);

        // Card Panel
        JPanel cardPanel = new JPanel();
        cardPanel.setPreferredSize(new Dimension(400, 550));
        cardPanel.setBackground(new Color(0, 0, 0, 140));
        cardPanel.setLayout(new BorderLayout());
        cardPanel.setBorder(BorderFactory.createEmptyBorder(30, 30, 30, 30));

        // Title
        JLabel title = new JLabel("Super Admin Dashboard", JLabel.CENTER);
        title.setFont(new Font("Segoe UI", Font.BOLD, 26));
        title.setForeground(Color.WHITE);
        title.setBorder(BorderFactory.createEmptyBorder(10, 10, 30, 10));

        // Buttons Panel (added Smart Dashboard button)
        JPanel buttonPanel = new JPanel(new GridLayout(9, 1, 15, 15));
        buttonPanel.setOpaque(false);

        String[] labels = {
            "Add Category", "Add Item", "Delete Item",
            "View Items", "View Orders", "Low Stocks",
            "Smart Dashboard", "Reset", "Logout"
        };

        JButton[] buttons = new JButton[labels.length];
        for (int i = 0; i < labels.length; i++) {
            buttons[i] = createRedBlackButton(labels[i]);
            buttonPanel.add(buttons[i]);
        }

        // Action Listeners
        buttons[0].addActionListener(e -> new CategoryFrame().setVisible(true));
        buttons[1].addActionListener(e -> new AddItemFrame().setVisible(true));
        buttons[2].addActionListener(e -> new DeleteItemFrame().setVisible(true));
        buttons[3].addActionListener(e -> new ViewItemsFrame().setVisible(true));
        buttons[4].addActionListener(e -> new ViewOrdersFrame().setVisible(true));
        buttons[5].addActionListener(e -> new LowStockAlertFrame().setVisible(true)); // New feature

        // Smart Dashboard button (index 6)
        buttons[6].addActionListener(e -> new SmartDashboardFrame().setVisible(true));

        buttons[7].addActionListener(e -> {
            int confirm = JOptionPane.showConfirmDialog(this, "Are you sure you want to reset all data?", "Confirm Reset", JOptionPane.YES_NO_OPTION);
            if (confirm == JOptionPane.YES_OPTION) {
                FileDatabase.resetAllData();
                JOptionPane.showMessageDialog(this, "All data has been reset successfully.");
            }
        });

        buttons[8].addActionListener(e -> {
            new LoginFrame().setVisible(true);
            dispose();
        });

        // Add to layout
        cardPanel.add(title, BorderLayout.NORTH);
        cardPanel.add(buttonPanel, BorderLayout.CENTER);
        backgroundPanel.add(cardPanel);
    }

    private JButton createRedBlackButton(String text) {
        JButton button = new JButton(text);
        button.setPreferredSize(new Dimension(300, 45));
        button.setFont(new Font("Segoe UI", Font.BOLD, 16));
        button.setFocusPainted(false);
        button.setBackground(new Color(25, 25, 25));
        button.setForeground(Color.WHITE);
        button.setBorder(BorderFactory.createLineBorder(Color.RED, 2));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        button.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent evt) {
                button.setBackground(Color.RED);
                button.setForeground(Color.BLACK);
            }

            @Override
            public void mouseExited(MouseEvent evt) {
                button.setBackground(new Color(25, 25, 25));
                button.setForeground(Color.WHITE);
            }
        });
        return button;
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new SuperAdminDashboard().setVisible(true));
    }
}
