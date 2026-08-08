import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.awt.event.*;

public class AddItemFrame extends JFrame {
    public AddItemFrame() {
        setTitle("Add New Item");
        setSize(600, 450);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        // Gradient background
        JPanel backgroundPanel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2d = (Graphics2D) g;
                int width = getWidth();
                int height = getHeight();
                GradientPaint gp = new GradientPaint(0, 0, new Color(230, 247, 255), 0, height, new Color(200, 230, 255));
                g2d.setPaint(gp);
                g2d.fillRect(0, 0, width, height);
            }
        };
        backgroundPanel.setLayout(new GridBagLayout());
        add(backgroundPanel);

        JPanel cardPanel = new JPanel();
        cardPanel.setPreferredSize(new Dimension(450, 350));
        cardPanel.setBackground(Color.WHITE);
        cardPanel.setLayout(new GridBagLayout());
        cardPanel.setBorder(new CompoundBorder(
                new LineBorder(new Color(120, 180, 255), 2, true),
                new EmptyBorder(20, 30, 20, 30)
        ));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(12, 10, 12, 10);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.WEST;

        Font labelFont = new Font("Segoe UI", Font.BOLD, 16);
        Font fieldFont = new Font("Segoe UI", Font.PLAIN, 15);

        JLabel titleLabel = new JLabel("➕ Add New Item");
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 20));
        titleLabel.setForeground(new Color(60, 90, 150));
        gbc.gridwidth = 2;
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.anchor = GridBagConstraints.CENTER;
        cardPanel.add(titleLabel, gbc);

        gbc.anchor = GridBagConstraints.WEST;
        gbc.gridwidth = 1;

        JLabel catLbl = new JLabel("Category:");
        catLbl.setFont(labelFont);
        gbc.gridx = 0;
        gbc.gridy = 1;
        cardPanel.add(catLbl, gbc);

        JComboBox<String> categoryBox = new JComboBox<>();
        for (String cat : FileDatabase.getCategories()) categoryBox.addItem(cat);
        categoryBox.setFont(fieldFont);
        gbc.gridx = 1;
        cardPanel.add(categoryBox, gbc);

        JLabel nameLbl = new JLabel("Item Name:");
        nameLbl.setFont(labelFont);
        gbc.gridx = 0;
        gbc.gridy = 2;
        cardPanel.add(nameLbl, gbc);

        JTextField nameField = new JTextField();
        nameField.setFont(fieldFont);
        gbc.gridx = 1;
        cardPanel.add(nameField, gbc);

        JLabel priceLbl = new JLabel("Price:");
        priceLbl.setFont(labelFont);
        gbc.gridx = 0;
        gbc.gridy = 3;
        cardPanel.add(priceLbl, gbc);

        JTextField priceField = new JTextField();
        priceField.setFont(fieldFont);
        gbc.gridx = 1;
        cardPanel.add(priceField, gbc);

        JLabel qtyLbl = new JLabel("Quantity:");
        qtyLbl.setFont(labelFont);
        gbc.gridx = 0;
        gbc.gridy = 4;
        cardPanel.add(qtyLbl, gbc);

        JTextField qtyField = new JTextField();
        qtyField.setFont(fieldFont);
        gbc.gridx = 1;
        cardPanel.add(qtyField, gbc);

        JButton addBtn = new JButton("✔ Add Item");
        addBtn.setBackground(new Color(100, 149, 237));
        addBtn.setForeground(Color.WHITE);
        addBtn.setFont(new Font("Segoe UI", Font.BOLD, 16));
        addBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        addBtn.setFocusPainted(false);
        addBtn.setBorder(new EmptyBorder(10, 20, 10, 20));

        addBtn.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                addBtn.setBackground(new Color(70, 130, 230));
            }

            @Override
            public void mouseExited(MouseEvent e) {
                addBtn.setBackground(new Color(100, 149, 237));
            }
        });

        gbc.gridx = 0;
        gbc.gridy = 5;
        gbc.gridwidth = 2;
        gbc.anchor = GridBagConstraints.CENTER;
        cardPanel.add(addBtn, gbc);

        backgroundPanel.add(cardPanel);

        addBtn.addActionListener(e -> {
            try {
                String cat = (String) categoryBox.getSelectedItem();
                String name = nameField.getText().trim();
                double price = Double.parseDouble(priceField.getText().trim());
                int qty = Integer.parseInt(qtyField.getText().trim());

                FileDatabase.addItem(new Item(cat, name, price, qty));
                JOptionPane.showMessageDialog(this, "Item added or updated successfully");

                nameField.setText("");
                priceField.setText("");
                qtyField.setText("");
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(this, "Invalid input! Please enter valid numbers.");
            }
        });
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new AddItemFrame().setVisible(true));
    }
}
