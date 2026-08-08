import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.awt.event.*;
import java.util.List;

public class CategoryFrame extends JFrame {
    private JTextField field;
    private final JTextArea area;

    public CategoryFrame() {
        setTitle("Add Category");
        setSize(500, 400);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setUndecorated(true); // Removes window border

        // Custom background panel with gradient
        JPanel mainPanel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2d = (Graphics2D) g;
                Color color1 = new Color(255, 215, 180);
                Color color2 = new Color(255, 165, 130);
                GradientPaint gp = new GradientPaint(0, 0, color1, 0, getHeight(), color2);
                g2d.setPaint(gp);
                g2d.fillRect(0, 0, getWidth(), getHeight());
            }
        };
        mainPanel.setLayout(null);
        setContentPane(mainPanel);

        // Title label
        JLabel title = new JLabel("Add New Category");
        title.setFont(new Font("Segoe UI", Font.BOLD, 22));
        title.setBounds(150, 20, 250, 30);
        title.setForeground(Color.DARK_GRAY);
        mainPanel.add(title);

        // Input label
        JLabel lbl = new JLabel("Category Name:");
        lbl.setBounds(60, 80, 130, 30);
        lbl.setFont(new Font("Segoe UI", Font.PLAIN, 16));
        mainPanel.add(lbl);

        // Text field
        field = new JTextField();
        field.setBounds(200, 80, 200, 30);
        field.setFont(new Font("Segoe UI", Font.PLAIN, 16));
        field.setBorder(new LineBorder(Color.GRAY, 1, true));
        mainPanel.add(field);

        // Add button
        JButton btn = new JButton("Add Category");
        btn.setBounds(170, 130, 150, 35);
        btn.setFocusPainted(false);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 14));
        btn.setBackground(new Color(0, 123, 255));
        btn.setForeground(Color.WHITE);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setBorder(new LineBorder(new Color(0, 100, 200), 1, true));

        // Hover effect
        btn.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                btn.setBackground(new Color(0, 100, 200));
            }

            @Override
            public void mouseExited(MouseEvent e) {
                btn.setBackground(new Color(0, 123, 255));
            }
        });

        mainPanel.add(btn);

        // Category list
        area = new JTextArea();
        area.setEditable(false);
        area.setFont(new Font("Consolas", Font.PLAIN, 14));
        area.setBorder(new EmptyBorder(10, 10, 10, 10));
        JScrollPane pane = new JScrollPane(area);
        pane.setBounds(60, 190, 380, 160);
        pane.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(Color.GRAY, 1, true),
                "Available Categories",
                TitledBorder.LEFT,
                TitledBorder.TOP,
                new Font("Segoe UI", Font.BOLD, 14),
                Color.DARK_GRAY
        ));
        mainPanel.add(pane);

        refresh();

        // Action listener with duplicate check
        btn.addActionListener(e -> {
            String cat = field.getText().trim();
            if (!cat.isEmpty()) {
                List<String> cats = FileDatabase.getCategories();
                boolean exists = false;
                for (String existingCat : cats) {
                    if (existingCat.equalsIgnoreCase(cat)) {
                        exists = true;
                        break;
                    }
                }

                if (exists) {
                    JOptionPane.showMessageDialog(this, "The Category Already Exists", "Duplicate Category", JOptionPane.WARNING_MESSAGE);
                } else {
                    FileDatabase.addCategory(cat);
                    field.setText("");
                    refresh();
                }
            }
        });

        // Close button
        JButton closeBtn = new JButton("X");
        closeBtn.setBounds(465, 5, 30, 25);
        closeBtn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        closeBtn.setForeground(Color.WHITE);
        closeBtn.setBackground(Color.RED);
        closeBtn.setFocusPainted(false);
        closeBtn.setBorder(null);
        closeBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        closeBtn.addActionListener(e -> dispose());
        mainPanel.add(closeBtn);
    }

    private void refresh() {
        List<String> cats = FileDatabase.getCategories();
        area.setText("");
        for (String c : cats) {
            area.append("• " + c + "\n");
        }
    }
}
