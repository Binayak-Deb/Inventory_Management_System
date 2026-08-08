import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.*;
import java.awt.*;
import java.util.List;
import javax.swing.Timer;

public class LowStockAlertFrame extends JFrame {
    private final JTable table;
    private final DefaultTableModel model;
    private static final int MIN_STOCK = 10;

    public LowStockAlertFrame() {
        setTitle("Low Stock Alert");
        setSize(950, 650);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setLocationRelativeTo(null);

        // 🌈 Gradient background
        JPanel background = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2d = (Graphics2D) g;
                GradientPaint gp = new GradientPaint(
                        0, 0, new Color(35, 45, 65),
                        getWidth(), getHeight(), new Color(10, 20, 40));
                g2d.setPaint(gp);
                g2d.fillRect(0, 0, getWidth(), getHeight());
            }
        };
        background.setLayout(new BorderLayout(15, 15));
        background.setBorder(new EmptyBorder(20, 20, 20, 20));

        JLabel title = new JLabel("⚠️ Low Stock Items", JLabel.CENTER);
        title.setFont(new Font("Segoe UI Semibold", Font.BOLD, 30));
        title.setForeground(Color.WHITE);
        title.setBorder(new EmptyBorder(10, 0, 20, 0));
        background.add(title, BorderLayout.NORTH);

        // Table model setup
        String[] columns = {"Category", "Item Name", "Price", "Quantity", "Action"};
        model = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return column == 4;
            }

            @Override
            public Class<?> getColumnClass(int columnIndex) {
                if (columnIndex == 2) return Double.class;
                if (columnIndex == 3) return Integer.class;
                return Object.class;
            }
        };

        table = new JTable(model) {
            private boolean blinkOn = false;
            {
                new Timer(600, e -> {
                    blinkOn = !blinkOn;
                    repaint();
                }).start();
                setRowHeight(36);
            }

            @Override
            public Component prepareRenderer(TableCellRenderer renderer, int row, int column) {
                Component c = super.prepareRenderer(renderer, row, column);
                if (getRowCount() == 0) return c;

                int qty = Integer.parseInt(getValueAt(row, 3).toString());
                if (qty < MIN_STOCK)
                    c.setBackground(blinkOn ? new Color(255, 60, 60) : new Color(255, 120, 120));
                else
                    c.setBackground(row % 2 == 0 ? new Color(240, 245, 255) : new Color(225, 235, 255));

                if (isRowSelected(row))
                    c.setBackground(new Color(80, 100, 200));

                c.setForeground(Color.BLACK);
                return c;
            }
        };

        table.setFont(new Font("Segoe UI", Font.PLAIN, 15));
        table.setGridColor(new Color(180, 200, 250));
        table.setShowVerticalLines(false);

        JTableHeader header = table.getTableHeader();
        header.setFont(new Font("Segoe UI Semibold", Font.BOLD, 18));
        header.setForeground(Color.WHITE);
        header.setBackground(new Color(60, 90, 180));
        header.setPreferredSize(new Dimension(header.getWidth(), 40));
        header.setReorderingAllowed(false);

        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.getViewport().setBackground(new Color(250, 250, 250));
        scrollPane.setBorder(new CompoundBorder(
                new LineBorder(new Color(100, 120, 200), 1, true),
                new EmptyBorder(10, 10, 10, 10)));

        background.add(scrollPane, BorderLayout.CENTER);

        // Renderer and editor
        table.getColumn("Action").setCellRenderer(new ButtonRenderer());
        table.getColumn("Action").setCellEditor(new ButtonEditor(new JCheckBox()));

        loadLowStockItems();
        add(background);
    }

    private void loadLowStockItems() {
        if (table.isEditing()) table.getCellEditor().stopCellEditing();
        model.setRowCount(0);
        List<Item> items = FileDatabase.getItems();

        for (Item item : items) {
            if (item.getQuantity() < MIN_STOCK) {
                model.addRow(new Object[]{
                        item.getCategory(),
                        item.getName(),
                        item.getPrice(),
                        item.getQuantity(),
                        "Restock"
                });
            }
        }
    }

    // ✨ Modern Restock Dialog ✨
    private int showModernRestockDialog(Item item) {
        JDialog dialog = new JDialog(this, "Restock " + item.getName(), true);
        dialog.setSize(420, 280);
        dialog.setLocationRelativeTo(this);
        dialog.setLayout(new BorderLayout());
        dialog.setUndecorated(true);

        // Outer background
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(new CompoundBorder(new LineBorder(new Color(90, 110, 200), 3, true),
                new EmptyBorder(20, 25, 20, 25)));
        panel.setBackground(new Color(25, 30, 50));

        JLabel title = new JLabel("Restock Item", JLabel.CENTER);
        title.setFont(new Font("Segoe UI", Font.BOLD, 24));
        title.setForeground(Color.WHITE);
        panel.add(title, BorderLayout.NORTH);

        // Form
        JPanel center = new JPanel(new GridLayout(3, 1, 8, 8));
        center.setOpaque(false);

        JLabel nameLabel = new JLabel("Item: " + item.getName());
        nameLabel.setForeground(Color.LIGHT_GRAY);
        nameLabel.setFont(new Font("Segoe UI", Font.PLAIN, 16));
        center.add(nameLabel);

        JLabel qtyLabel = new JLabel("Current Quantity: " + item.getQuantity());
        qtyLabel.setForeground(Color.LIGHT_GRAY);
        qtyLabel.setFont(new Font("Segoe UI", Font.PLAIN, 16));
        center.add(qtyLabel);

        SpinnerNumberModel spinnerModel = new SpinnerNumberModel(5, 1, Integer.MAX_VALUE, 1);
        JSpinner spinner = new JSpinner(spinnerModel);
        spinner.setFont(new Font("Segoe UI", Font.BOLD, 16));
        spinner.setBorder(new LineBorder(new Color(100, 120, 255), 2, true));
        center.add(spinner);
        panel.add(center, BorderLayout.CENTER);

        // Buttons
        JPanel btnPanel = new JPanel();
        btnPanel.setOpaque(false);

        JButton okBtn = new JButton("✅ Restock");
        okBtn.setBackground(new Color(70, 130, 255));
        okBtn.setForeground(Color.WHITE);
        okBtn.setFont(new Font("Segoe UI", Font.BOLD, 15));
        okBtn.setFocusPainted(false);
        okBtn.setBorder(new EmptyBorder(8, 15, 8, 15));

        JButton cancelBtn = new JButton("✖ Cancel");
        cancelBtn.setBackground(new Color(200, 80, 80));
        cancelBtn.setForeground(Color.WHITE);
        cancelBtn.setFont(new Font("Segoe UI", Font.BOLD, 15));
        cancelBtn.setFocusPainted(false);
        cancelBtn.setBorder(new EmptyBorder(8, 15, 8, 15));

        btnPanel.add(okBtn);
        btnPanel.add(cancelBtn);
        panel.add(btnPanel, BorderLayout.SOUTH);

        dialog.add(panel);

        final int[] result = {-1};

        okBtn.addActionListener(e -> {
            result[0] = (Integer) spinner.getValue();
            dialog.dispose();
        });
        cancelBtn.addActionListener(e -> dialog.dispose());

        dialog.setVisible(true);
        return result[0];
    }

    private void restockItem(Item item) {
        int addQty = showModernRestockDialog(item);
        if (addQty <= 0) return;

        List<Item> all = FileDatabase.getItems();
        boolean updated = false;
        for (Item i : all) {
            if (i.getName().equalsIgnoreCase(item.getName())
                    && i.getCategory().equalsIgnoreCase(item.getCategory())) {
                i.setQuantity(i.getQuantity() + addQty);
                updated = true;
                break;
            }
        }

        if (updated) {
            FileDatabase.updateItems(all);
            JOptionPane.showMessageDialog(this,
                    "✅ " + item.getName() + " restocked successfully!\nAdded " + addQty + " units.",
                    "Success", JOptionPane.INFORMATION_MESSAGE);
            loadLowStockItems();
        } else {
            JOptionPane.showMessageDialog(this, "Error: Item not found.", "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    // --- Button Renderer ---
    private class ButtonRenderer extends JButton implements TableCellRenderer {
        public ButtonRenderer() {
            setOpaque(true);
            setBackground(new Color(70, 130, 255));
            setForeground(Color.WHITE);
            setFont(new Font("Segoe UI", Font.BOLD, 13));
            setBorder(new LineBorder(new Color(60, 110, 200), 1, true));
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                                                       boolean isSelected, boolean hasFocus, int row, int column) {
            setText("Restock");
            return this;
        }
    }

    // --- Button Editor ---
    private class ButtonEditor extends DefaultCellEditor {
        private final JButton button;
        private int editingRow = -1;

        public ButtonEditor(JCheckBox checkBox) {
            super(checkBox);
            button = new JButton("Restock");
            button.setOpaque(true);
            button.setBackground(new Color(70, 130, 255));
            button.setForeground(Color.WHITE);
            button.setFont(new Font("Segoe UI", Font.BOLD, 13));
            button.setBorder(new LineBorder(new Color(60, 110, 200), 1, true));

            button.addActionListener(e -> {
                if (editingRow >= 0) {
                    String category = model.getValueAt(editingRow, 0).toString();
                    String name = model.getValueAt(editingRow, 1).toString();

                    Item found = null;
                    for (Item it : FileDatabase.getItems()) {
                        if (it.getName().equalsIgnoreCase(name)
                                && it.getCategory().equalsIgnoreCase(category)) {
                            found = it;
                            break;
                        }
                    }
                    fireEditingStopped();
                    if (found != null) restockItem(found);
                } else {
                    fireEditingStopped();
                }
            });
        }

        @Override
        public Component getTableCellEditorComponent(JTable table, Object value,
                                                     boolean isSelected, int row, int column) {
            editingRow = row;
            return button;
        }

        @Override
        public Object getCellEditorValue() {
            return "Restock";
        }

        @Override
        public boolean stopCellEditing() {
            editingRow = -1;
            return super.stopCellEditing();
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new LowStockAlertFrame().setVisible(true));
    }
}
