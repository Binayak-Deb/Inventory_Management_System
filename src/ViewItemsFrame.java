import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.*;
import java.awt.*;
import java.util.*;
import java.util.List;
import javax.swing.Timer;

public class ViewItemsFrame extends JFrame {
    private static final int MIN_STOCK = 10;

    public ViewItemsFrame() {
        setTitle("View Items");
        setSize(950, 700);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setLayout(new BorderLayout(15, 15));

        // Gradient background panel
        JPanel backgroundPanel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2d = (Graphics2D) g;
                GradientPaint gp = new GradientPaint(0, 0, new Color(240, 245, 255), getWidth(), getHeight(), new Color(220, 230, 255));
                g2d.setPaint(gp);
                g2d.fillRect(0, 0, getWidth(), getHeight());
            }
        };
        backgroundPanel.setLayout(new BoxLayout(backgroundPanel, BoxLayout.Y_AXIS));
        backgroundPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        // Retrieve items and group by category
        Map<String, List<Item>> categoryMap = new LinkedHashMap<>();
        for (Item item : FileDatabase.getItems()) {
            categoryMap.computeIfAbsent(item.getCategory(), k -> new ArrayList<>()).add(item);
        }

        for (Map.Entry<String, List<Item>> entry : categoryMap.entrySet()) {
            String category = entry.getKey();
            List<Item> itemList = entry.getValue();

            String[] columns = {"Name", "Price", "Quantity"};
            DefaultTableModel model = new DefaultTableModel(columns, 0) {
                @Override
                public boolean isCellEditable(int row, int column) {
                    return false;
                }
            };

            for (Item item : itemList) {
                model.addRow(new Object[]{item.getName(), item.getPrice(), item.getQuantity()});
            }

            JTable table = new JTable(model) {
                private boolean blinkOn = false;

                {
                    // Timer for blinking rows
                    new Timer(700, e -> {
                        blinkOn = !blinkOn;
                        repaint();
                    }).start();
                }

                @Override
                public Component prepareRenderer(TableCellRenderer renderer, int row, int column) {
                    Component comp = super.prepareRenderer(renderer, row, column);
                    int qty = Integer.parseInt(getValueAt(row, 2).toString());

                    if (qty < MIN_STOCK) {
                        if (blinkOn) {
                            comp.setBackground(new Color(255, 100, 100));
                        } else {
                            comp.setBackground(new Color(255, 160, 160));
                        }
                    } else {
                        comp.setBackground(row % 2 == 0 ? Color.WHITE : new Color(240, 247, 255));
                    }

                    if (isRowSelected(row)) {
                        comp.setBackground(new Color(180, 200, 255));
                    }

                    return comp;
                }
            };

            table.setRowHeight(35);
            table.setFont(new Font("Segoe UI", Font.PLAIN, 15));
            table.setGridColor(new Color(220, 230, 240));

            JTableHeader header = table.getTableHeader();
            header.setFont(new Font("Segoe UI Semibold", Font.BOLD, 16));
            header.setForeground(Color.WHITE);
            header.setBackground(new Color(80, 130, 255));
            header.setReorderingAllowed(false);
            header.setPreferredSize(new Dimension(header.getWidth(), 35));

            JScrollPane scrollPane = new JScrollPane(table);
            scrollPane.setBorder(new EmptyBorder(10, 10, 10, 10));
            scrollPane.getViewport().setBackground(Color.WHITE);
            scrollPane.setPreferredSize(new Dimension(880, Math.min(itemList.size() * 35 + 80, 300)));

            JPanel catPanel = new JPanel(new BorderLayout()) {
                @Override
                protected void paintComponent(Graphics g) {
                    super.paintComponent(g);
                    Graphics2D g2 = (Graphics2D) g;
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(Color.WHITE);
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 25, 25);
                }
            };
            catPanel.setOpaque(false);
            catPanel.setBorder(new CompoundBorder(
                    new EmptyBorder(10, 10, 10, 10),
                    BorderFactory.createLineBorder(new Color(180, 200, 250), 1)));

            JLabel label = new JLabel("Category: " + category, SwingConstants.LEFT);
            label.setFont(new Font("Segoe UI", Font.BOLD, 20));
            label.setForeground(new Color(50, 80, 160));
            label.setBorder(new EmptyBorder(10, 10, 10, 10));

            catPanel.add(label, BorderLayout.NORTH);
            catPanel.add(scrollPane, BorderLayout.CENTER);

            backgroundPanel.add(catPanel);
            backgroundPanel.add(Box.createRigidArea(new Dimension(0, 25)));
        }

        JScrollPane mainScrollPane = new JScrollPane(backgroundPanel);
        mainScrollPane.setBorder(null);
        mainScrollPane.getVerticalScrollBar().setUnitIncrement(16);
        add(mainScrollPane, BorderLayout.CENTER);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new ViewItemsFrame().setVisible(true));
    }
}
