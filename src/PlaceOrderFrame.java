import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.*;
import javax.swing.RowFilter;
import javax.swing.table.TableRowSorter;
import javax.swing.event.*;
import java.awt.*;
import java.awt.event.*;
import java.util.*;
import java.util.List;
import java.util.stream.Collectors;
import java.util.regex.Pattern;

/**
 * PlaceOrderFrame - with auto-suggestion (prefix / multi-word progressive
 * matching) plus three bug fixes:
 *
 *  1. Stale table selection after search/reset. Swapping in a new
 *     TableRowSorter (or hiding a category panel) does NOT invalidate an
 *     existing row selection. Previously this meant "Add to Cart" could add
 *     the wrong item (or an item from a now-hidden category) after a search.
 *     Fixed by clearing all table selections whenever the visible dataset
 *     changes (clearAllTableSelections()).
 *
 *  2. Quantity field accepted "0" (adds a worthless $0 cart line) and
 *     accepted arbitrarily long digit strings that overflow int, causing an
 *     uncaught NumberFormatException. Fixed with a length-bounded regex, a
 *     try/catch around parsing, and an explicit quantity >= 1 check.
 *
 *  3. Category name was recovered by casting a JScrollPane's border to
 *     TitledBorder and stripping "Category: " off its title - fragile and
 *     only works by accident. Replaced with a proper parallel
 *     `categoryNames` list built once at construction time.
 *
 * Requirements: your existing Item, FileDatabase, ReceiptFrame,
 * NormalAdminDashboard classes.
 *
 * Notes:
 * - Assumes Item has: getName(), getCategory(), getPrice(), getQuantity().
 */
public class PlaceOrderFrame extends JFrame {

    private final List<JTable> itemTables = new ArrayList<>();
    private final List<DefaultTableModel> itemModels = new ArrayList<>();
    private final List<JPanel> categoryPanels = new ArrayList<>();   // parallel to tables/models
    private final List<String> categoryNames = new ArrayList<>();    // parallel to tables/models
    private final JTable cartTable;
    private final DefaultTableModel cartModel;
    private final JTextField quantityField;
    private final JLabel totalLabel;

    private JTextField searchField;         // search input
    private JComboBox<String> searchMode;   // "Item Name" or "Category"
    private JButton searchButton;
    private JButton resetButton;

    private List<Item> allItems;
    private double totalBill = 0;

    // Suggestion UI
    private final JPopupMenu suggestionPopup = new JPopupMenu();
    private final JList<String> suggestionList = new JList<>();
    private final DefaultListModel<String> suggestionListModel = new DefaultListModel<>();
    private final int SUGGESTION_LIMIT = 10;

    public PlaceOrderFrame() {
        setTitle("Place Order");
        setSize(1100, 600);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout(8, 8));
        getContentPane().setBackground(Color.WHITE);

        // load items from your FileDatabase
        allItems = FileDatabase.getItems();

        // ---- TOP: Search bar and mode selector ----
        JPanel searchPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 8));
        searchPanel.setBackground(Color.WHITE);

        JLabel searchLabel = new JLabel("Search:");
        searchLabel.setFont(new Font("Segoe UI", Font.PLAIN, 15));
        searchField = new JTextField(22);
        searchField.setFont(new Font("Segoe UI", Font.PLAIN, 14));

        searchMode = new JComboBox<>(new String[]{"Item Name", "Category"});
        searchMode.setFont(new Font("Segoe UI", Font.PLAIN, 14));

        searchButton = new JButton("Search");
        searchButton.setFont(new Font("Segoe UI", Font.BOLD, 13));
        searchButton.setBackground(new Color(70, 130, 180));
        searchButton.setForeground(Color.WHITE);
        searchButton.setFocusPainted(false);

        resetButton = new JButton("Reset");
        resetButton.setFont(new Font("Segoe UI", Font.BOLD, 13));
        resetButton.setBackground(new Color(120, 120, 120));
        resetButton.setForeground(Color.WHITE);
        resetButton.setFocusPainted(false);

        searchPanel.add(searchLabel);
        searchPanel.add(searchField);
        searchPanel.add(searchMode);
        searchPanel.add(searchButton);
        searchPanel.add(resetButton);

        add(searchPanel, BorderLayout.NORTH);

        // Suggestion popup initialization
        suggestionList.setModel(suggestionListModel);
        suggestionList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        suggestionList.setFocusable(false);
        JScrollPane suggestionScroll = new JScrollPane(suggestionList);
        suggestionScroll.setBorder(null);
        suggestionPopup.setBorder(BorderFactory.createLineBorder(Color.GRAY));
        suggestionPopup.add(suggestionScroll);

        // listeners for suggestion selection (mouse)
        suggestionList.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int idx = suggestionList.locationToIndex(e.getPoint());
                if (idx >= 0) selectSuggestion(suggestionListModel.getElementAt(idx));
            }
        });

        // Document listener for live suggestions
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { updateSuggestions(); }
            public void removeUpdate(DocumentEvent e) { updateSuggestions(); }
            public void changedUpdate(DocumentEvent e) { updateSuggestions(); }
        });

        // Key listener for navigation in suggestion list and triggering search
        searchField.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (suggestionPopup.isVisible()) {
                    if (e.getKeyCode() == KeyEvent.VK_DOWN) {
                        int next = Math.min(suggestionListModel.getSize() - 1,
                                Math.max(0, suggestionList.getSelectedIndex() + 1));
                        suggestionList.setSelectedIndex(next);
                        suggestionList.ensureIndexIsVisible(next);
                        e.consume();
                    } else if (e.getKeyCode() == KeyEvent.VK_UP) {
                        int prev = Math.max(0, suggestionList.getSelectedIndex() - 1);
                        suggestionList.setSelectedIndex(prev);
                        suggestionList.ensureIndexIsVisible(prev);
                        e.consume();
                    } else if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                        String selected = suggestionList.getSelectedValue();
                        if (selected != null) {
                            selectSuggestion(selected);
                            e.consume();
                        } else {
                            // no suggestion selected, perform normal search
                            doSearch();
                        }
                    } else if (e.getKeyCode() == KeyEvent.VK_ESCAPE) {
                        hideSuggestions();
                    }
                } else {
                    if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                        doSearch();
                        e.consume();
                    }
                }
            }
        });

        // When search mode changes, update suggestions source and hide popup
        searchMode.addActionListener(e -> {
            hideSuggestions();
            updateSuggestions();
        });

        // Search action and reset action
        searchButton.addActionListener(e -> doSearch());
        resetButton.addActionListener(e -> resetSearch());

        // ---- CENTER: Left (available items by category) and right (cart) ----
        JPanel itemPanel = new JPanel();
        itemPanel.setLayout(new BoxLayout(itemPanel, BoxLayout.Y_AXIS));
        itemPanel.setBackground(Color.WHITE);

        JScrollPane itemScrollPane = new JScrollPane(itemPanel);
        itemScrollPane.setBorder(null);
        itemScrollPane.getVerticalScrollBar().setUnitIncrement(12);

        // Build category map in insertion order
        Map<String, List<Item>> categoryMap = new LinkedHashMap<>();
        for (Item item : allItems) {
            categoryMap.putIfAbsent(item.getCategory(), new ArrayList<>());
            categoryMap.get(item.getCategory()).add(item);
        }

        // For each category create table and a compact panel (no large fixed gaps)
        for (Map.Entry<String, List<Item>> entry : categoryMap.entrySet()) {
            String category = entry.getKey();
            List<Item> items = entry.getValue();

            String[] columns = {"Name", "Price", "Quantity"};
            DefaultTableModel model = new DefaultTableModel(columns, 0) {
                // make cells non-editable
                public boolean isCellEditable(int row, int column) {
                    return false;
                }
            };

            JTable table = new JTable(model) {
                public Component prepareRenderer(TableCellRenderer renderer, int row, int column) {
                    Component c = super.prepareRenderer(renderer, row, column);
                    if (!isRowSelected(row)) {
                        c.setBackground(row % 2 == 0 ? Color.WHITE : new Color(245, 245, 245));
                    }
                    return c;
                }
            };

            // styling consistent with your previous UI
            table.setRowHeight(24);
            table.setFont(new Font("Segoe UI", Font.PLAIN, 14));
            table.getTableHeader().setFont(new Font("Segoe UI Semibold", Font.PLAIN, 15));
            table.setGridColor(Color.LIGHT_GRAY);
            table.setSelectionBackground(new Color(210, 230, 255));
            table.setSelectionForeground(Color.BLACK);
            table.setFillsViewportHeight(false);

            // add rows
            for (Item item : items) {
                model.addRow(new Object[]{item.getName(), item.getPrice(), item.getQuantity()});
            }

            // ensure only one table selection at a time
            table.addMouseListener(new java.awt.event.MouseAdapter() {
                public void mousePressed(java.awt.event.MouseEvent e) {
                    for (JTable t : itemTables) {
                        if (t != table) t.clearSelection();
                    }
                }
            });

            // Put table into a scroll pane with a titled border.
            JScrollPane tableScroll = new JScrollPane(table);
            tableScroll.setBorder(BorderFactory.createTitledBorder(
                    BorderFactory.createLineBorder(Color.BLACK),
                    "Category: " + category,
                    TitledBorder.LEFT,
                    TitledBorder.TOP,
                    new Font("Segoe UI", Font.BOLD, 15),
                    Color.BLACK
            ));

            // IMPORTANT: compute compact preferred height so there's no big vertical gap.
            // height = header height (~24) + rows * rowHeight + padding, capped to 180
            int headerHeight = table.getTableHeader().getPreferredSize().height;
            int rows = Math.max(1, model.getRowCount());
            int height = Math.min(180, headerHeight + rows * table.getRowHeight() + 8);
            tableScroll.setPreferredSize(new Dimension(Short.MAX_VALUE, height));
            tableScroll.setMaximumSize(new Dimension(Short.MAX_VALUE, height));
            tableScroll.setAlignmentX(Component.LEFT_ALIGNMENT);

            // a container panel with minimal insets so categories are close to each other
            JPanel categoryPanel = new JPanel(new BorderLayout());
            categoryPanel.setBorder(BorderFactory.createEmptyBorder(3, 3, 3, 3));
            categoryPanel.setBackground(Color.WHITE);
            categoryPanel.add(tableScroll, BorderLayout.CENTER);

            // store references for later search filtering / lookups
            itemTables.add(table);
            itemModels.add(model);
            categoryPanels.add(categoryPanel);
            categoryNames.add(category);

            itemPanel.add(categoryPanel);
        }

        // Left panel titled border
        JPanel leftPanel = new JPanel(new BorderLayout(6, 6));
        leftPanel.setBackground(Color.WHITE);
        TitledBorder leftTitle = BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(Color.BLACK, 2),
                "Available Items");
        leftTitle.setTitleFont(new Font("Segoe UI", Font.BOLD, 17));
        leftPanel.setBorder(leftTitle);
        leftPanel.add(itemScrollPane, BorderLayout.CENTER);

        // === Right side: cart ===
        String[] cartCols = {"Name", "Quantity", "Price", "Category", "Subtotal"};
        cartModel = new DefaultTableModel(cartCols, 0) {
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        cartTable = new JTable(cartModel);
        cartTable.setRowHeight(24);
        cartTable.setFont(new Font("Segoe UI", Font.PLAIN, 14));

        JScrollPane cartScrollPane = new JScrollPane(cartTable);
        cartScrollPane.setPreferredSize(new Dimension(400, 300));

        JPanel rightPanel = new JPanel(new BorderLayout(6, 6));
        rightPanel.setBackground(Color.WHITE);
        TitledBorder rightTitle = BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(new Color(0, 128, 0), 2),
                "Shopping Cart");
        rightTitle.setTitleFont(new Font("Segoe UI", Font.BOLD, 17));
        rightPanel.setBorder(rightTitle);
        rightPanel.add(cartScrollPane, BorderLayout.CENTER);

        JPanel centerPanel = new JPanel(new GridLayout(1, 2, 12, 0));
        centerPanel.setBackground(Color.WHITE);
        centerPanel.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        centerPanel.add(leftPanel);
        centerPanel.add(rightPanel);

        add(centerPanel, BorderLayout.CENTER);

        // ---- Bottom buttons and quantity ----
        JPanel bottomPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 10));
        bottomPanel.setBackground(Color.WHITE);

        JLabel qtyLabel = new JLabel("Quantity:");
        qtyLabel.setFont(new Font("Segoe UI", Font.PLAIN, 16));
        quantityField = new JTextField(6);
        quantityField.setFont(new Font("Segoe UI", Font.PLAIN, 16));

        JButton addToCartBtn = createStyledButton("Add to Cart", new Color(30, 144, 255));
        JButton placeOrderBtn = createStyledButton("Place Order", new Color(46, 139, 87));
        JButton cancelBtn = createStyledButton("Cancel", new Color(220, 20, 60));
        JButton backBtn = createStyledButton("Back", new Color(105, 105, 105));

        addToCartBtn.addActionListener(e -> addToCart());
        placeOrderBtn.addActionListener(e -> placeOrder());
        cancelBtn.addActionListener(e -> cancelOrder());
        backBtn.addActionListener(e -> goBack());

        totalLabel = new JLabel("Total: $0.00");
        totalLabel.setFont(new Font("Segoe UI", Font.BOLD, 18));

        bottomPanel.add(qtyLabel);
        bottomPanel.add(quantityField);
        bottomPanel.add(addToCartBtn);
        bottomPanel.add(placeOrderBtn);
        bottomPanel.add(cancelBtn);
        bottomPanel.add(backBtn);
        bottomPanel.add(totalLabel);

        add(bottomPanel, BorderLayout.SOUTH);

        // final repaint/pack adjustments
        revalidate();
        repaint();
    }

    // ---- search implementation ----
    private void doSearch() {
        String text = searchField.getText().trim();
        String mode = (String) searchMode.getSelectedItem();

        // BUG FIX: whenever the visible/filtered dataset is about to change,
        // drop any existing selection first. Without this, a previously
        // selected row can silently point at the wrong item after the
        // table is re-filtered, or remain "selected" inside a category
        // panel that's about to be hidden.
        clearAllTableSelections();

        if (text.isEmpty()) {
            // if empty, simply reset (shows all)
            resetSearch();
            return;
        }

        // lower-case text for contains matching
        String lower = text.toLowerCase();

        if ("Category".equals(mode)) {
            // show only categories whose title contains the searched text
            boolean any = false;
            for (int i = 0; i < categoryPanels.size(); i++) {
                JPanel catPanel = categoryPanels.get(i);
                // BUG FIX: category name now comes from the categoryNames
                // list built at construction time, instead of parsing it
                // back out of the JScrollPane's TitledBorder text.
                String categoryName = categoryNames.get(i);
                boolean matches = categoryName != null && categoryName.toLowerCase().contains(lower);
                catPanel.setVisible(matches);
                if (matches) any = true;
            }
            // if none matched, show message and don't hide everything
            if (!any) {
                JOptionPane.showMessageDialog(this, "No category matches found.");
                resetSearch();
            } else {
                revalidate();
                repaint();
                // scroll to first visible category
                scrollToFirstVisibleCategory();
            }

            // clear any row sorters - we want complete category tables
            for (JTable t : itemTables) t.setRowSorter(null);

        } else {
            // Item Name search: hide categories with zero matching rows, and set row filters on those with matches.
            boolean anyMatch = false;
            for (int i = 0; i < itemModels.size(); i++) {
                DefaultTableModel model = itemModels.get(i);
                JTable table = itemTables.get(i);
                JPanel catPanel = categoryPanels.get(i);

                // build a case-insensitive RowFilter for column 0 (Name)
                TableRowSorter<DefaultTableModel> sorter = new TableRowSorter<>(model);
                RowFilter<DefaultTableModel, Object> rf;
                try {
                    rf = RowFilter.regexFilter("(?i)" + Pattern.quote(text), 0); // escape special chars
                } catch (Exception ex) {
                    rf = RowFilter.regexFilter("(?i)" + text, 0);
                }
                sorter.setRowFilter(rf);
                table.setRowSorter(sorter);

                // determine if this table has any visible rows after filter
                if (sorter.getViewRowCount() > 0) {
                    catPanel.setVisible(true);
                    anyMatch = true;
                    // scroll to first matching row in this table
                    int viewRow = 0; // first visible
                    Rectangle rect = table.getCellRect(viewRow, 0, true);
                    table.scrollRectToVisible(rect);
                } else {
                    catPanel.setVisible(false);
                    table.setRowSorter(null);
                }
            }

            if (!anyMatch) {
                JOptionPane.showMessageDialog(this, "No item matches found.");
                resetSearch();
            } else {
                revalidate();
                repaint();
                scrollToFirstVisibleCategory();
            }
        }
    }

    private void scrollToFirstVisibleCategory() {
        // Try to scroll the main container to show the first visible category panel
        // Find the first visible category panel and request focus/scroll parent to it
        for (JPanel p : categoryPanels) {
            if (p.isVisible()) {
                p.scrollRectToVisible(new Rectangle(0, 0, 10, 10));
                break;
            }
        }
    }

    private void resetSearch() {
        searchField.setText("");
        searchMode.setSelectedIndex(0); // Item Name
        hideSuggestions();
        // show all category panels and clear row sorters
        for (int i = 0; i < categoryPanels.size(); i++) {
            categoryPanels.get(i).setVisible(true);
            itemTables.get(i).setRowSorter(null);
        }
        // BUG FIX: dataset just changed back to "everything visible" - drop
        // any stale selection so a hidden/filtered-out row can't be added.
        clearAllTableSelections();
        revalidate();
        repaint();
    }

    /** Clears the selection on every item table. Called whenever search or
     *  reset changes which rows/categories are visible, so a stale selection
     *  can never be used to add the wrong (or a hidden) item to the cart. */
    private void clearAllTableSelections() {
        for (JTable t : itemTables) {
            t.clearSelection();
        }
    }

    // ---- suggestion helper methods (UPDATED matching logic) ----
    private void updateSuggestions() {
        SwingUtilities.invokeLater(() -> {
            String text = searchField.getText();
            if (text == null) text = "";
            text = text.trim();
            suggestionListModel.clear();

            if (text.isEmpty()) {
                hideSuggestions();
                return;
            }

            String mode = (String) searchMode.getSelectedItem();
            String lower = text.toLowerCase();

            // split user input tokens by whitespace for multi-word progressive matching
            String[] inputTokens = lower.split("\\s+");

            List<String> suggestions;
            if ("Category".equalsIgnoreCase(mode)) {
                // distinct categories using prefix matching (multi-token)
                suggestions = allItems.stream()
                        .map(Item::getCategory)
                        .filter(Objects::nonNull)
                        .map(String::trim)
                        .map(s -> s)
                        .distinct()
                        .filter(cat -> categoryMatchesPrefix(cat, inputTokens))
                        .limit(SUGGESTION_LIMIT)
                        .collect(Collectors.toList());
            } else {
                // Item Name suggestions using prefix & multi-word progressive matching
                suggestions = allItems.stream()
                        .map(Item::getName)
                        .filter(Objects::nonNull)
                        .map(String::trim)
                        .distinct()
                        .filter(name -> nameMatchesPrefix(name, inputTokens))
                        .limit(SUGGESTION_LIMIT)
                        .collect(Collectors.toList());
            }

            if (suggestions.isEmpty()) {
                hideSuggestions();
                return;
            }

            // populate list model
            suggestions.forEach(suggestionListModel::addElement);

            suggestionList.setSelectedIndex(0);

            // Ensure the popup sizing matches the text field width (and a reasonable height)
            suggestionList.setVisibleRowCount(Math.min(suggestions.size(), SUGGESTION_LIMIT));
            suggestionList.ensureIndexIsVisible(0);
            suggestionPopup.setFocusable(false);

            // compute width - at least searchField width
            int pw = Math.max(searchField.getWidth(), 200);
            suggestionList.setFixedCellWidth(pw);
            suggestionPopup.setPopupSize(pw, Math.min(200, suggestionList.getPreferredSize().height + 6));

            // Show popup just under the searchField
            if (!suggestionPopup.isVisible()) {
                suggestionPopup.show(searchField, 0, searchField.getHeight());
            } else {
                suggestionPopup.revalidate();
                suggestionPopup.repaint();
            }
        });
    }

    // Match logic for item names:
    // - If input has one token: match if the FIRST word of the product name starts with that token.
    // - If input has multiple tokens: require product name to have at least as many words,
    //   and each token must match the start of the corresponding product word.
    private boolean nameMatchesPrefix(String name, String[] inputTokens) {
        if (name == null || name.isEmpty()) return false;
        String lowerName = name.toLowerCase();
        String[] nameWords = lowerName.split("\\s+");
        if (inputTokens.length == 1) {
            // Single token: match first word prefix only
            return nameWords.length > 0 && nameWords[0].startsWith(inputTokens[0]);
        } else {
            // Multi-token: match sequential words
            if (nameWords.length < inputTokens.length) return false;
            for (int i = 0; i < inputTokens.length; i++) {
                if (!nameWords[i].startsWith(inputTokens[i])) return false;
            }
            return true;
        }
    }

    // Similar logic for categories
    private boolean categoryMatchesPrefix(String category, String[] inputTokens) {
        if (category == null || category.isEmpty()) return false;
        String lowerCat = category.toLowerCase();
        String[] catWords = lowerCat.split("\\s+");
        if (inputTokens.length == 1) {
            return catWords.length > 0 && catWords[0].startsWith(inputTokens[0]);
        } else {
            if (catWords.length < inputTokens.length) return false;
            for (int i = 0; i < inputTokens.length; i++) {
                if (!catWords[i].startsWith(inputTokens[i])) return false;
            }
            return true;
        }
    }

    private void hideSuggestions() {
        if (suggestionPopup.isVisible()) suggestionPopup.setVisible(false);
    }

    private void selectSuggestion(String value) {
        searchField.setText(value);
        hideSuggestions();
        doSearch();
    }

    // ---- UI helper for buttons ----
    private JButton createStyledButton(String text, Color bgColor) {
        JButton btn = new JButton(text);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 14));
        btn.setBackground(bgColor);
        btn.setForeground(Color.WHITE);
        btn.setFocusPainted(false);
        btn.setBorder(BorderFactory.createEmptyBorder(6, 12, 6, 12));
        return btn;
    }

    // ---- addToCart, placeOrder, cancelOrder, goBack (adapted from your previous) ----
    private void addToCart() {
        for (int i = 0; i < itemTables.size(); i++) {
            JTable table = itemTables.get(i);
            int viewRow = table.getSelectedRow();
            if (viewRow != -1) {
                DefaultTableModel model = itemModels.get(i);
                String quantityText = quantityField.getText().trim();

                // BUG FIX: "0" used to pass this check (adds a worthless
                // $0 cart line), and very long digit strings would overflow
                // int and throw an uncaught NumberFormatException below.
                // A length-bounded regex plus an explicit try/catch closes
                // both holes.
                if (!quantityText.matches("\\d{1,7}")) {
                    JOptionPane.showMessageDialog(this,
                            "Enter a valid quantity (a whole number).");
                    return;
                }

                int quantity;
                try {
                    quantity = Integer.parseInt(quantityText);
                } catch (NumberFormatException ex) {
                    JOptionPane.showMessageDialog(this,
                            "Enter a valid quantity (a whole number).");
                    return;
                }

                if (quantity < 1) {
                    JOptionPane.showMessageDialog(this, "Quantity must be at least 1.");
                    return;
                }

                int modelRow = table.convertRowIndexToModel(viewRow);
                String name = model.getValueAt(modelRow, 0).toString();
                double price = Double.parseDouble(model.getValueAt(modelRow, 1).toString());
                int available = Integer.parseInt(model.getValueAt(modelRow, 2).toString());

                if (quantity > available) {
                    JOptionPane.showMessageDialog(this, "Not enough quantity available.");
                    return;
                }

                // BUG FIX: category now comes from the categoryNames list
                // instead of parsing it out of the enclosing JScrollPane's
                // TitledBorder title.
                String category = categoryNames.get(i);

                double subtotal = quantity * price;
                totalBill += subtotal;

                cartModel.addRow(new Object[]{name, quantity, price, category, subtotal});
                model.setValueAt(available - quantity, modelRow, 2);
                totalLabel.setText("Total: $" + String.format("%.2f", totalBill));
                quantityField.setText("");
                return;
            }
        }
        JOptionPane.showMessageDialog(this, "Please select an item.");
    }

    private void placeOrder() {
        if (cartModel.getRowCount() == 0) {
            JOptionPane.showMessageDialog(this, "Cart is empty.");
            return;
        }

        String orderId = "ORD" + System.currentTimeMillis();
        List<String> receiptItems = new ArrayList<>();
        StringBuilder orderText = new StringBuilder();

        for (int i = 0; i < cartModel.getRowCount(); i++) {
            String name = cartModel.getValueAt(i, 0).toString();
            int quantity = Integer.parseInt(cartModel.getValueAt(i, 1).toString());
            double price = Double.parseDouble(cartModel.getValueAt(i, 2).toString());
            double subtotal = Double.parseDouble(cartModel.getValueAt(i, 4).toString());

            FileDatabase.placeOrder(name, quantity);
            orderText.append(name).append(" x").append(quantity).append(" = $")
                    .append(String.format("%.2f", subtotal)).append("\n");

            receiptItems.add(String.format("%-15s %-5d %-7.2f %-7.2f",
                    name, quantity, price, subtotal));
        }

        orderText.append("Total: $").append(String.format("%.2f", totalBill));
        FileDatabase.addOrder(orderText.toString());

        new ReceiptFrame(orderId, receiptItems, totalBill);

        dispose();
        new NormalAdminDashboard();
    }

    private void cancelOrder() {
        cartModel.setRowCount(0);
        totalBill = 0;
        totalLabel.setText("Total: $0.00");
        quantityField.setText("");

        // reload items from FileDatabase to restore quantities (if underlying DB changed)
        allItems = FileDatabase.getItems();

        // repopulate item models using the stored category name for each table
        for (int i = 0; i < itemModels.size(); i++) {
            DefaultTableModel model = itemModels.get(i);
            model.setRowCount(0);

            // BUG FIX: category now comes from the categoryNames list
            // instead of parsing it out of the enclosing JScrollPane's
            // TitledBorder title.
            String category = categoryNames.get(i);

            for (Item item : allItems) {
                if (item.getCategory().equals(category)) {
                    model.addRow(new Object[]{item.getName(), item.getPrice(), item.getQuantity()});
                }
            }

            JTable table = itemTables.get(i);
            // ensure no sorter remains set
            table.setRowSorter(null);

            // update the scroll pane preferred size for compact layout
            JScrollPane scroll = (JScrollPane) table.getParent().getParent();
            int headerHeight = table.getTableHeader().getPreferredSize().height;
            int rows = Math.max(1, model.getRowCount());
            int height = Math.min(180, headerHeight + rows * table.getRowHeight() + 8);
            scroll.setPreferredSize(new Dimension(Short.MAX_VALUE, height));
            scroll.setMaximumSize(new Dimension(Short.MAX_VALUE, height));
        }

        // BUG FIX: cart/quantities were just reset - drop any stale selection.
        clearAllTableSelections();

        // show all categories again
        for (JPanel p : categoryPanels) p.setVisible(true);
        revalidate();
        repaint();
    }

    private void goBack() {
        dispose();
        new NormalAdminDashboard();
    }
}