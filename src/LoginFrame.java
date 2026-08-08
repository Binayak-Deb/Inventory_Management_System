import javax.swing.*;
import java.awt.*;
import java.awt.event.*;

public class LoginFrame extends JFrame {
    public LoginFrame() {
        setTitle("Login");
        setSize(700, 600);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        // Load background image
        ImageIcon backgroundImage = new ImageIcon("C:\\Users\\ASUS VIVOBOOK\\Downloads\\Image_20260402_212939.png\\");

        // Custom background panel
        JPanel backgroundPanel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                g.drawImage(backgroundImage.getImage(), 0, 0, getWidth(), getHeight(), this);
            }
        };
        backgroundPanel.setLayout(null);

        // Center of the right section
        int formWidth = 250;
        int formX = 525 - (formWidth / 2);
        int yStart = 180;

        Font labelFont = new Font("Segoe UI", Font.BOLD, 16);
        Font fieldFont = new Font("Segoe UI", Font.PLAIN, 15);
        Color green = new Color(0, 160, 100);

        // Username Label
        JLabel userLbl = new JLabel("Username:");
        userLbl.setBounds(formX, yStart, formWidth, 30);
        userLbl.setFont(labelFont);
        userLbl.setForeground(new Color(34, 34, 34));
        backgroundPanel.add(userLbl);

        // Modern Username Field
        JTextField userField = new JTextField();
        userField.setBounds(formX, yStart + 35, formWidth, 35);
        userField.setFont(fieldFont);
        userField.setBackground(new Color(240, 255, 240));
        userField.setBorder(BorderFactory.createLineBorder(green, 2, true));
        backgroundPanel.add(userField);

        // Password Label
        JLabel passLbl = new JLabel("Password:");
        passLbl.setBounds(formX, yStart + 85, formWidth, 30);
        passLbl.setFont(labelFont);
        passLbl.setForeground(new Color(34, 34, 34));
        backgroundPanel.add(passLbl);

        // Modern Password Field
        JPasswordField passField = new JPasswordField();
        passField.setBounds(formX, yStart + 120, formWidth, 35);
        passField.setFont(fieldFont);
        passField.setBackground(new Color(240, 255, 240));
        passField.setBorder(BorderFactory.createLineBorder(green, 2, true));
        backgroundPanel.add(passField);

        // Styled Login Button
        JButton loginBtn = new JButton("Login");
        loginBtn.setBounds(formX, yStart + 175, formWidth, 40);
        loginBtn.setFont(new Font("Segoe UI", Font.BOLD, 16));
        loginBtn.setForeground(Color.WHITE);
        loginBtn.setBackground(green);
        loginBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        loginBtn.setFocusPainted(false);
        loginBtn.setBorder(BorderFactory.createLineBorder(new Color(0, 100, 60), 2, true));
        loginBtn.setOpaque(true);

        // Hover effect
        loginBtn.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) {
                loginBtn.setBackground(green.darker());
            }

            public void mouseExited(MouseEvent e) {
                loginBtn.setBackground(green);
            }
        });

        backgroundPanel.add(loginBtn);

        // Action listener
        loginBtn.addActionListener(e -> {
            String username = userField.getText().trim();
            String password = new String(passField.getPassword()).trim();
            if (username.equals("tanjil") && password.equals("51")) {
                new SuperAdminDashboard().setVisible(true);
                dispose();
            } else if (username.equals("binayak") && password.equals("16")) {
                new NormalAdminDashboard().setVisible(true);
                dispose();
            } else {
                JOptionPane.showMessageDialog(this, "Invalid Credentials!");
            }
        });

        setContentPane(backgroundPanel);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new LoginFrame().setVisible(true));
    }
}
