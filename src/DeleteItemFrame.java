import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.*;
import java.util.List;

public class DeleteItemFrame extends JFrame {

    private JTable table;
    private DefaultTableModel model;
    private JComboBox<String> categoryComboBox;
    private Map<String, List<Item>> categoryMap;

    public DeleteItemFrame() {
        setTitle("Delete Item");
        setSize(800, 500);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        // Top Panel with Category Dropdown
        JPanel topPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        topPanel.add(new JLabel("Select Category:"));
        categoryComboBox = new JComboBox<>();
        topPanel.add(categoryComboBox);
        add(topPanel, BorderLayout.NORTH);

        // Table Model & Table
        String[] columnNames = {"Item Name", "Price", "Quantity"};
        model = new DefaultTableModel(columnNames, 0);
        table = new JTable(model);
        table.setRowHeight(25);
        table.getTableHeader().setFont(new Font("Arial", Font.BOLD, 14));
        table.setFont(new Font("Arial", Font.PLAIN, 13));
        add(new JScrollPane(table), BorderLayout.CENTER);

        // Delete Button
        JButton deleteBtn = new JButton("Delete Selected Item");
        deleteBtn.setFont(new Font("Arial", Font.BOLD, 14));
        deleteBtn.setBackground(Color.RED);
        deleteBtn.setForeground(Color.WHITE);
        add(deleteBtn, BorderLayout.SOUTH);

        // Load items grouped by category
        loadItemsByCategory();

        // Populate category dropdown
        for (String category : categoryMap.keySet()) {
            categoryComboBox.addItem(category);
        }

        // Show initial category
        if (categoryComboBox.getItemCount() > 0) {
            updateTable((String) categoryComboBox.getSelectedItem());
        }

        // Action: change category selection
        categoryComboBox.addActionListener(e -> {
            String selectedCategory = (String) categoryComboBox.getSelectedItem();
            updateTable(selectedCategory);
        });

        // Action: delete selected item
        deleteBtn.addActionListener(e -> {
            int row = table.getSelectedRow();
            if (row != -1) {
                String itemName = (String) model.getValueAt(row, 0);
                FileDatabase.deleteItem(itemName);

                // Remove from model and refresh category data
                String currentCategory = (String) categoryComboBox.getSelectedItem();
                model.removeRow(row);
                loadItemsByCategory();
                updateTable(currentCategory);

                JOptionPane.showMessageDialog(this, "Item Deleted Successfully.");
            } else {
                JOptionPane.showMessageDialog(this, "Please select an item to delete.");
            }
        });
    }

    private void loadItemsByCategory() {
        categoryMap = new LinkedHashMap<>();
        List<Item> allItems = FileDatabase.getItems();
        for (Item item : allItems) {
            categoryMap.computeIfAbsent(item.getCategory(), k -> new ArrayList<>()).add(item);
        }
    }

    private void updateTable(String category) {
        model.setRowCount(0);
        List<Item> items = categoryMap.getOrDefault(category, new ArrayList<>());
        for (Item item : items) {
            model.addRow(new Object[]{
                item.getName(),
                item.getPrice(),
                item.getQuantity()
            });
        }
    }
}
