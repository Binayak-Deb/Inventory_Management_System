import javax.swing.*;
import java.awt.*;
import java.awt.event.*;

public class NormalAdminDashboard extends JFrame {

    public NormalAdminDashboard() {
        setTitle("Normal Admin Dashboard");
        setSize(1000, 650);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        // Gradient green and white background panel
        JPanel backgroundPanel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2d = (Graphics2D) g;
                int width = getWidth();
                int height = getHeight();
                Color color1 = Color.WHITE;
                Color color2 = new Color(200, 255, 200); // light green
                GradientPaint gp = new GradientPaint(0, 0, color1, 0, height, color2);
                g2d.setPaint(gp);
                g2d.fillRect(0, 0, width, height);
            }
        };
        backgroundPanel.setLayout(new GridBagLayout());
        add(backgroundPanel, BorderLayout.CENTER);

        // Main card panel (rounded with green shadow effect)
        JPanel cardPanel = new JPanel();
        cardPanel.setLayout(new BoxLayout(cardPanel, BoxLayout.Y_AXIS));
        cardPanel.setPreferredSize(new Dimension(420, 430));
        cardPanel.setBackground(new Color(255, 255, 255, 245));
        cardPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0, 160, 100), 2),
                BorderFactory.createEmptyBorder(30, 30, 30, 30)
        ));

        // Rounded wrapper for card
        JPanel roundedWrapper = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g;
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int arc = 35;
                g2.setColor(new Color(255, 255, 255, 240));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), arc, arc);
                g2.setColor(new Color(0, 180, 110));
                g2.setStroke(new BasicStroke(2));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
                super.paintComponent(g);
            }
        };
        roundedWrapper.setOpaque(false);
        roundedWrapper.setLayout(new BorderLayout());
        roundedWrapper.add(cardPanel, BorderLayout.CENTER);
        roundedWrapper.setPreferredSize(new Dimension(460, 470));
        backgroundPanel.add(roundedWrapper);

        // Title label
        JLabel title = new JLabel("Normal Admin Panel");
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        title.setFont(new Font("Segoe UI", Font.BOLD, 28));
        title.setForeground(new Color(0, 130, 80));
        title.setBorder(BorderFactory.createEmptyBorder(0, 0, 30, 0));
        cardPanel.add(title);

        // Button style
        Font btnFont = new Font("Segoe UI", Font.BOLD, 16);
        Color primaryGreen = new Color(0, 160, 100);
        Color logoutRed = new Color(220, 20, 60);

        JButton placeOrderBtn = createStyledButton("➕ Place Order", btnFont, primaryGreen);
        JButton viewItemsBtn = createStyledButton("📦 View Items", btnFont, primaryGreen);
        JButton viewOrdersBtn = createStyledButton("📑 View Orders", btnFont, primaryGreen);
        JButton logoutBtn = createStyledButton("🚪 Logout", btnFont, logoutRed);

        // Add buttons
        cardPanel.add(placeOrderBtn);
        cardPanel.add(Box.createRigidArea(new Dimension(0, 15)));
        cardPanel.add(viewItemsBtn);
        cardPanel.add(Box.createRigidArea(new Dimension(0, 15)));
        cardPanel.add(viewOrdersBtn);
        cardPanel.add(Box.createRigidArea(new Dimension(0, 15)));
        cardPanel.add(logoutBtn);

        // Button Actions
        placeOrderBtn.addActionListener(e -> new PlaceOrderFrame().setVisible(true));
        viewItemsBtn.addActionListener(e -> new ViewItemsFrame().setVisible(true));
        viewOrdersBtn.addActionListener(e -> new ViewOrdersFrame().setVisible(true));
        logoutBtn.addActionListener(e -> {
            new LoginFrame().setVisible(true);
            dispose();
        });
    }

    private JButton createStyledButton(String text, Font font, Color bgColor) {
        JButton button = new JButton(text);
        button.setFont(font);
        button.setBackground(bgColor);
        button.setForeground(Color.WHITE);
        button.setFocusPainted(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setAlignmentX(Component.CENTER_ALIGNMENT);
        button.setMaximumSize(new Dimension(250, 45));
        button.setBorder(BorderFactory.createEmptyBorder(10, 20, 10, 20));
        button.setOpaque(true);

        // Hover effect
        button.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent evt) {
                button.setBackground(bgColor.darker());
            }

            @Override
            public void mouseExited(MouseEvent evt) {
                button.setBackground(bgColor);
            }
        });

        return button;
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new NormalAdminDashboard().setVisible(true));
    }
}
