import javax.swing.*;
import javax.swing.border.Border;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.Arc2D;
import java.util.*;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * SmartDashboardFrame - modern dark analytics dashboard.
 *
 * Data pipeline (parsing, aggregation, recommendation engine) is unchanged
 * from the corrected version. This revision focuses entirely on visual
 * design: a dark "slate" theme, accent-colored KPI cards with icon badges,
 * a gradient bar chart, a donut-style category chart, progress-bar style
 * product comparisons, and color-coded recommendation chips.
 */
public class SmartDashboardFrame extends JFrame {

    // ---------- Theme ----------
    private static final Color BG_TOP = new Color(15, 23, 42);
    private static final Color BG_BOTTOM = new Color(26, 35, 62);
    private static final Color CARD_BG = new Color(30, 41, 59);
    private static final Color CARD_BG_ALT = new Color(37, 49, 71);
    private static final Color BORDER_SUBTLE = new Color(51, 65, 85);
    private static final Color TEXT_PRIMARY = new Color(241, 245, 249);
    private static final Color TEXT_SECONDARY = new Color(148, 163, 184);

    private static final Color ACCENT_INDIGO = new Color(99, 102, 241);
    private static final Color ACCENT_TEAL = new Color(45, 212, 191);
    private static final Color ACCENT_AMBER = new Color(251, 191, 36);
    private static final Color ACCENT_ROSE = new Color(244, 63, 94);
    private static final Color ACCENT_BLUE = new Color(56, 189, 248);
    private static final Color ACCENT_EMERALD = new Color(52, 211, 153);

    private static final Font FONT_TITLE = new Font("Segoe UI", Font.BOLD, 26);
    private static final Font FONT_SUBTITLE = new Font("Segoe UI", Font.PLAIN, 13);
    private static final Font FONT_SECTION_TITLE = new Font("Segoe UI", Font.BOLD, 13);
    private static final Font FONT_CARD_LABEL = new Font("Segoe UI", Font.BOLD, 11);
    private static final Font FONT_KPI_VALUE = new Font("Segoe UI", Font.BOLD, 30);
    private static final Font FONT_CAPTION = new Font("Segoe UI", Font.PLAIN, 11);
    private static final Font FONT_CAPTION_BOLD = new Font("Segoe UI", Font.BOLD, 11);
    private static final Font FONT_BODY = new Font("Segoe UI", Font.PLAIN, 13);

    // Low stock threshold used consistently across summary + recommendations
    private static final int LOW_STOCK_THRESHOLD = 5;

    // Parsed totals
    private final Map<String, Integer> totalSold = new LinkedHashMap<>();
    // Snapshot of items (stock/category/price)
    private final Map<String, ItemSnapshot> productSnapshot = new HashMap<>();
    private final DefaultListModel<String> recModel = new DefaultListModel<>();

    // UI
    private final BarChartPanel barChart = new BarChartPanel();
    private final PieChartPanel pieChart = new PieChartPanel();
    private final ProductComparePanel comparePanel = new ProductComparePanel();
    private final JComboBox<String> productCombo = new JComboBox<>();
    private final JList<String> recList = new JList<>(recModel);

    // Top summary cards
    private final JLabel totalProductsLabel = new JLabel("0");
    private final JLabel totalSoldLabel = new JLabel("0");
    private final JLabel uniqueProductsLabel = new JLabel("0");
    private final JLabel lowStockLabel = new JLabel("0");

    // Parsing pattern for a single item line: "Name xQty = $Subtotal"
    private static final Pattern LINE_PATTERN =
            Pattern.compile("^\\s*(.+?)\\s+x(\\d+)\\s*=\\s*\\$?[0-9.,]+\\s*$", Pattern.CASE_INSENSITIVE);

    public SmartDashboardFrame() {
        setTitle("Smart Dashboard");
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setSize(1180, 800);
        setMinimumSize(new Dimension(980, 680));
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout(18, 18)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g;
                GradientPaint gp = new GradientPaint(0, 0, BG_TOP, getWidth(), getHeight(), BG_BOTTOM);
                g2.setPaint(gp);
                g2.fillRect(0, 0, getWidth(), getHeight());
            }
        };
        root.setBorder(new EmptyBorder(22, 26, 26, 26));
        setContentPane(root);

        JPanel topSection = new JPanel();
        topSection.setOpaque(false);
        topSection.setLayout(new BoxLayout(topSection, BoxLayout.Y_AXIS));
        topSection.add(buildHeaderBar());
        topSection.add(Box.createVerticalStrut(20));
        topSection.add(buildTopSummary());
        root.add(topSection, BorderLayout.NORTH);

        JPanel centerGrid = new JPanel(new GridLayout(2, 2, 18, 18));
        centerGrid.setOpaque(false);
        centerGrid.add(wrapPanel("Top Selling Products", "\uD83C\uDFC6", ACCENT_INDIGO, barChart));
        centerGrid.add(wrapPanel("Category Share", "\uD83C\uDF67", ACCENT_BLUE, pieChart));

        productCombo.setFont(FONT_BODY);
        productCombo.setBackground(CARD_BG_ALT);
        productCombo.setForeground(TEXT_PRIMARY);
        productCombo.setFocusable(false);
        productCombo.setPreferredSize(new Dimension(190, 30));
        centerGrid.add(wrapPanel("Product Summary", "\uD83D\uDD0D", ACCENT_TEAL, comparePanel, productCombo));

        centerGrid.add(wrapPanel("Smart Recommendations", "\uD83D\uDCA1", ACCENT_AMBER, buildRecommendationsList()));

        root.add(centerGrid, BorderLayout.CENTER);

        // initial load
        refreshAll();

        // product selection listener
        productCombo.addActionListener(e -> {
            String sel = (String) productCombo.getSelectedItem();
            if (sel != null) {
                comparePanel.setData(sel,
                        totalSold.getOrDefault(sel, 0),
                        productSnapshot.getOrDefault(sel,
                                new ItemSnapshot(sel, 0, "Uncategorized", 0.0)).stock);
            }
        });
    }

    // ---------- Header ----------
    private JPanel buildHeaderBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setOpaque(false);

        JPanel titleBlock = new JPanel();
        titleBlock.setOpaque(false);
        titleBlock.setLayout(new BoxLayout(titleBlock, BoxLayout.Y_AXIS));

        JLabel title = new JLabel("Smart Dashboard");
        title.setFont(FONT_TITLE);
        title.setForeground(TEXT_PRIMARY);

        JLabel subtitle = new JLabel("Real-time inventory & sales intelligence");
        subtitle.setFont(FONT_SUBTITLE);
        subtitle.setForeground(TEXT_SECONDARY);

        titleBlock.add(title);
        titleBlock.add(Box.createVerticalStrut(4));
        titleBlock.add(subtitle);
        bar.add(titleBlock, BorderLayout.WEST);

        PillButton refreshBtn = new PillButton("\u27F3  Refresh", ACCENT_INDIGO, lighten(ACCENT_INDIGO, 24));
        refreshBtn.addActionListener(e -> refreshAll());
        JPanel btnWrap = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        btnWrap.setOpaque(false);
        btnWrap.add(refreshBtn);
        bar.add(btnWrap, BorderLayout.EAST);

        return bar;
    }

    // ---------- KPI cards ----------
    private JPanel buildTopSummary() {
        JPanel top = new JPanel(new GridLayout(1, 4, 18, 18));
        top.setOpaque(false);
        top.add(makeKpiCard("Total Products", totalProductsLabel, "\uD83D\uDCE6", ACCENT_INDIGO,
                "Items currently tracked"));
        top.add(makeKpiCard("Total Sold (Units)", totalSoldLabel, "\uD83D\uDCC8", ACCENT_TEAL,
                "Units sold across all orders"));
        top.add(makeKpiCard("Unique Products Sold", uniqueProductsLabel, "\uD83E\uDDE9", ACCENT_BLUE,
                "Distinct SKUs with sales"));
        top.add(makeKpiCard("Low Stock Items", lowStockLabel, "\u26A0\uFE0F", ACCENT_ROSE,
                "At or below reorder threshold"));
        return top;
    }

    private JPanel makeKpiCard(String title, JLabel valueLabel, String icon, Color accent, String caption) {
        Card card = new Card(CARD_BG, 18);
        card.setPreferredSize(new Dimension(0, 152));
        card.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBorder(new EmptyBorder(18, 20, 16, 16));

        IconBadge badge = new IconBadge(icon, accent);
        badge.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(badge);
        content.add(Box.createVerticalStrut(12));

        JLabel titleLbl = new JLabel(spaced(title));
        titleLbl.setFont(FONT_CARD_LABEL);
        titleLbl.setForeground(TEXT_SECONDARY);
        titleLbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(titleLbl);
        content.add(Box.createVerticalStrut(4));

        valueLabel.setFont(FONT_KPI_VALUE);
        valueLabel.setForeground(TEXT_PRIMARY);
        valueLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(valueLabel);
        content.add(Box.createVerticalStrut(2));

        JLabel capLbl = new JLabel(caption);
        capLbl.setFont(FONT_CAPTION);
        capLbl.setForeground(TEXT_SECONDARY);
        capLbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(capLbl);

        card.add(content, BorderLayout.CENTER);

        card.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                updateSummaryCards();
            }
        });

        return card;
    }

    private void updateSummaryCards() {
        totalProductsLabel.setText(String.valueOf(productSnapshot.size()));

        int totalSoldSum = totalSold.values().stream().mapToInt(i -> i).sum();
        totalSoldLabel.setText(String.valueOf(totalSoldSum));

        uniqueProductsLabel.setText(String.valueOf(totalSold.size()));

        long lowStockCount = productSnapshot.values().stream()
                .filter(p -> p.stock <= LOW_STOCK_THRESHOLD)
                .count();
        lowStockLabel.setText(String.valueOf(lowStockCount));
    }

    // ---------- Card wrapper for charts / lists ----------
    private JPanel wrapPanel(String title, String icon, Color accent, JComponent comp) {
        return wrapPanel(title, icon, accent, comp, null);
    }

    private JPanel wrapPanel(String title, String icon, Color accent, JComponent comp, JComponent headerRight) {
        Card card = new Card(CARD_BG, 18);
        card.setLayout(new BorderLayout());

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.setBorder(new EmptyBorder(16, 20, 10, 20));

        JLabel h = new JLabel((icon != null ? icon + "  " : "") + spaced(title));
        h.setFont(FONT_SECTION_TITLE);
        h.setForeground(accent);
        header.add(h, BorderLayout.WEST);

        if (headerRight != null) {
            header.add(headerRight, BorderLayout.EAST);
        }
        card.add(header, BorderLayout.NORTH);

        comp.setOpaque(false);
        JPanel contentWrap = new JPanel(new BorderLayout());
        contentWrap.setOpaque(false);
        contentWrap.setBorder(new EmptyBorder(0, 16, 16, 16));
        contentWrap.add(comp, BorderLayout.CENTER);
        card.add(contentWrap, BorderLayout.CENTER);

        return card;
    }

    private JScrollPane buildRecommendationsList() {
        recList.setCellRenderer(new RecCellRenderer());
        recList.setBackground(CARD_BG);
        recList.setSelectionBackground(new Color(ACCENT_INDIGO.getRed(), ACCENT_INDIGO.getGreen(),
                ACCENT_INDIGO.getBlue(), 45));
        recList.setSelectionForeground(TEXT_PRIMARY);
        recList.setBorder(new EmptyBorder(2, 0, 2, 0));

        JScrollPane sp = new JScrollPane(recList);
        sp.setBorder(null);
        sp.setOpaque(false);
        sp.getViewport().setOpaque(false);
        sp.getVerticalScrollBar().setUnitIncrement(14);
        return sp;
    }

    // --- Data pipeline (unchanged logic) ---
    private void refreshAll() {
        parseOrders();
        loadItemsSnapshot();
        buildCharts();
        buildRecommendations();
        populateProductCombo();
        updateSummaryCards();

        if (productCombo.getItemCount() > 0) {
            productCombo.setSelectedIndex(0);
            String sel = (String) productCombo.getSelectedItem();
            comparePanel.setData(sel, totalSold.getOrDefault(sel, 0),
                    productSnapshot.getOrDefault(sel, new ItemSnapshot(sel, 0, "Uncategorized", 0.0)).stock);
        } else {
            comparePanel.clear();
        }
    }

    /**
     * FileDatabase.getOrders() returns one STRING PER ORDER, where each
     * string is a multi-line receipt ("Item x2 = $10.00\nItem2 x1 = $5.00\n
     * Total: $15.00"). Each order is split on newlines before applying the
     * per-line item/total parsing logic below.
     */
    private void parseOrders() {
        totalSold.clear();
        List<String> orderEntries = FileDatabase.getOrders();
        if (orderEntries == null || orderEntries.isEmpty()) return;

        for (String orderText : orderEntries) {
            if (orderText == null || orderText.isEmpty()) continue;

            String[] rawLines = orderText.split("\\r?\\n");
            List<String> block = new ArrayList<>();

            for (String raw : rawLines) {
                String line = raw == null ? "" : raw.trim();
                if (line.isEmpty()) continue;

                if (line.toLowerCase().startsWith("total")) {
                    processBlock(block);
                    block.clear();
                } else {
                    block.add(line);
                }
            }
            if (!block.isEmpty()) processBlock(block);
        }
    }

    private void processBlock(List<String> block) {
        for (String line : block) {
            Matcher m = LINE_PATTERN.matcher(line);
            if (m.matches()) {
                String name = m.group(1).trim();
                int qty = safeInt(m.group(2));
                totalSold.merge(name, qty, Integer::sum);
            } else {
                int idx = line.toLowerCase().indexOf(" x");
                if (idx > 0) {
                    String name = line.substring(0, idx).trim();
                    String rest = line.substring(idx + 2).trim();
                    String digits = rest.split("\\s+")[0].replaceAll("[^0-9]", "");
                    if (!digits.isEmpty()) {
                        int qty = safeInt(digits);
                        totalSold.merge(name, qty, Integer::sum);
                    }
                }
            }
        }
    }

    private int safeInt(String s) {
        try {
            return Integer.parseInt(s);
        } catch (Exception e) {
            return 0;
        }
    }

    private void loadItemsSnapshot() {
        productSnapshot.clear();
        try {
            List<Item> items = FileDatabase.getItems();
            if (items != null) {
                for (Item it : items) {
                    productSnapshot.put(it.getName(),
                            new ItemSnapshot(it.getName(), it.getQuantity(), it.getCategory(), it.getPrice()));
                }
            }
        } catch (Exception ex) {
            System.err.println("Warning reading items: " + ex.getMessage());
        }
        for (String sold : new HashSet<>(totalSold.keySet())) {
            productSnapshot.putIfAbsent(sold, new ItemSnapshot(sold, 0, "Uncategorized", 0.0));
        }
    }

    private void buildCharts() {
        List<Map.Entry<String, Integer>> sorted =
                totalSold.entrySet().stream()
                        .sorted(Map.Entry.<String, Integer>comparingByValue(Comparator.reverseOrder()))
                        .collect(Collectors.toList());
        barChart.setData(sorted);

        Map<String, Integer> byCat = new LinkedHashMap<>();
        for (Map.Entry<String, Integer> e : totalSold.entrySet()) {
            String name = e.getKey();
            int qty = e.getValue();
            String cat = productSnapshot.containsKey(name) ? productSnapshot.get(name).category : "Uncategorized";
            byCat.merge(cat, qty, Integer::sum);
        }
        pieChart.setData(byCat);
    }

    private void buildRecommendations() {
        recModel.clear();

        for (ItemSnapshot snap : productSnapshot.values()) {
            if (snap.stock <= LOW_STOCK_THRESHOLD) {
                recModel.addElement(String.format("\uD83D\uDEA8 CRITICAL LOW STOCK: %s", snap.name));
            }
        }

        List<Recommendation> mainRecs = new ArrayList<>();
        for (ItemSnapshot snap : productSnapshot.values()) {
            int sold = totalSold.getOrDefault(snap.name, 0);
            double forecast7 = sold * 7.0;
            int stock = snap.stock;

            String daysOfStockStr = (sold == 0) ? "\u221E" : String.format("%.1f days", stock / (double) sold);

            String recText;
            String type;
            int priority;

            if (forecast7 > stock * 1.5 && stock <= 10) {
                int suggested = (int) Math.ceil(forecast7 * 1.2 - stock);
                recText = String.format("\uD83D\uDED2 BUY %d: %s", suggested, snap.name);
                type = "BUY";
                priority = 1;
            } else if (stock > forecast7 * 3 && sold > 0) {
                recText = String.format("\uD83D\uDCE6 EXCESS STOCK: %s", snap.name);
                type = "EXCESS";
                priority = 2;
            } else if (stock > 0 && sold == 0) {
                recText = String.format("\u26A0\uFE0F NO SALES: %s", snap.name);
                type = "NO_SALES";
                priority = 3;
            } else {
                recText = String.format("\u2705 GOOD LEVEL: %s", snap.name);
                type = "GOOD";
                priority = 4;
            }

            mainRecs.add(new Recommendation(recText, type, priority,
                    snap.name, sold, forecast7, stock, daysOfStockStr));
        }

        mainRecs.sort(Comparator.comparingInt(r -> r.priority));
        for (Recommendation rec : mainRecs) {
            recModel.addElement(rec.text);
        }

        int totalProducts = productSnapshot.size();
        long lowStockCount = productSnapshot.values().stream()
                .filter(p -> p.stock <= LOW_STOCK_THRESHOLD)
                .count();
        long excessCount = productSnapshot.values().stream()
                .filter(p -> totalSold.getOrDefault(p.name, 0) > 0)
                .filter(p -> p.stock > totalSold.getOrDefault(p.name, 0) * 7 * 3)
                .count();

        recModel.addElement("");
        recModel.addElement(String.format("\uD83D\uDCCA SUMMARY: %d products | \uD83D\uDEA8 %d critical low | \uD83D\uDCE6 %d excess",
                totalProducts, lowStockCount, excessCount));
    }

    private void populateProductCombo() {
        productCombo.removeAllItems();
        List<String> names = new ArrayList<>(productSnapshot.keySet());
        Collections.sort(names);
        for (String n : names) productCombo.addItem(n);
    }

    // ---------- small design helpers ----------
    private static String spaced(String s) {
        StringBuilder sb = new StringBuilder();
        String up = s.toUpperCase();
        for (int i = 0; i < up.length(); i++) {
            sb.append(up.charAt(i));
            if (i < up.length() - 1) sb.append(' ');
        }
        return sb.toString();
    }

    private static Color lighten(Color c, int amt) {
        return new Color(Math.min(255, c.getRed() + amt), Math.min(255, c.getGreen() + amt),
                Math.min(255, c.getBlue() + amt));
    }

    private static void drawCenteredString(Graphics g, String text, Rectangle rect, Font font) {
        FontMetrics metrics = g.getFontMetrics(font);
        int x = rect.x + (rect.width - metrics.stringWidth(text)) / 2;
        int y = rect.y + ((rect.height - metrics.getHeight()) / 2) + metrics.getAscent();
        g.setFont(font);
        g.drawString(text, x, y);
    }

    private static void drawWrappedString(Graphics2D g, String text, int x, int y, int w, int h, Font f) {
        FontMetrics fm = g.getFontMetrics(f);
        int lineHeight = fm.getHeight();
        String[] words = text.split("\\s+");
        StringBuilder line = new StringBuilder();
        int cy = y;
        g.setFont(f);

        for (String word : words) {
            String test = (line.length() == 0 ? word : line + " " + word);
            if (fm.stringWidth(test) > w && line.length() > 0) {
                g.drawString(line.toString(), x, cy);
                cy += lineHeight;
                line = new StringBuilder(word);
            } else {
                line = new StringBuilder(test);
            }
        }
        if (line.length() > 0) g.drawString(line.toString(), x, cy);
    }

    // ---------- Helper data classes ----------
    private static class ItemSnapshot {
        final String name;
        final int stock;
        final String category;
        final double price;

        ItemSnapshot(String name, int stock, String category, double price) {
            this.name = name;
            this.stock = stock;
            this.category = category;
            this.price = price;
        }
    }

    private static class Recommendation {
        final String text;
        final String type;
        final int priority;
        final String name;
        final int sold;
        final double forecast7;
        final int stock;
        final String daysOfStock;

        Recommendation(String text, String type, int priority, String name,
                       int sold, double forecast7, int stock, String daysOfStock) {
            this.text = text;
            this.type = type;
            this.priority = priority;
            this.name = name;
            this.sold = sold;
            this.forecast7 = forecast7;
            this.stock = stock;
            this.daysOfStock = daysOfStock;
        }
    }

    // ---------- Reusable UI components ----------

    /** Rounded card with a soft drop shadow and subtle hover lift. */
    private static class Card extends JPanel {
        private final Color bg;
        private final int radius;
        private boolean hovered = false;

        Card(Color bg, int radius) {
            this.bg = bg;
            this.radius = radius;
            setOpaque(false);
            setLayout(new BorderLayout());
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    hovered = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hovered = false;
                    repaint();
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth() - 6, h = getHeight() - 6;

            int shadowAlpha = hovered ? 12 : 7;
            for (int i = 5; i > 0; i--) {
                g2.setColor(new Color(0, 0, 0, shadowAlpha));
                g2.fillRoundRect(3, 4 + i, w, h, radius, radius);
            }

            g2.setColor(hovered ? lighten(bg, 6) : bg);
            g2.fillRoundRect(0, 0, w, h, radius, radius);

            g2.setColor(BORDER_SUBTLE);
            g2.drawRoundRect(0, 0, w - 1, h - 1, radius, radius);
            g2.dispose();

            super.paintComponent(g);
        }
    }

    /** Small tinted rounded-square icon chip used on KPI cards. */
    private static class IconBadge extends JLabel {
        private final Color tint;

        IconBadge(String emoji, Color tint) {
            super(emoji, SwingConstants.CENTER);
            this.tint = tint;
            setFont(new Font("Segoe UI Emoji", Font.PLAIN, 20));
            setPreferredSize(new Dimension(46, 46));
            setMaximumSize(new Dimension(46, 46));
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(tint.getRed(), tint.getGreen(), tint.getBlue(), 40));
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /** Flat, rounded, hover-highlighted button used for the Refresh action. */
    private static class PillButton extends JButton {
        private final Color base;
        private final Color hover;
        private boolean hovered = false;

        PillButton(String text, Color base, Color hover) {
            super(text);
            this.base = base;
            this.hover = hover;
            setForeground(Color.WHITE);
            setFont(new Font("Segoe UI", Font.BOLD, 13));
            setFocusPainted(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setBorder(new EmptyBorder(10, 22, 10, 22));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    hovered = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hovered = false;
                    repaint();
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(hovered ? hover : base);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 24, 24);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /** Color-coded row renderer for the recommendations list. */
    private static class RecCellRenderer extends JPanel implements ListCellRenderer<String> {
        private final JLabel label = new JLabel();

        RecCellRenderer() {
            setLayout(new BorderLayout());
            setOpaque(true);
            label.setFont(FONT_BODY);
            add(label, BorderLayout.CENTER);
        }

        @Override
        public Component getListCellRendererComponent(JList<? extends String> list, String value, int index,
                                                        boolean isSelected, boolean cellHasFocus) {
            if (value == null || value.trim().isEmpty()) {
                setBackground(CARD_BG);
                setBorder(new EmptyBorder(3, 12, 3, 12));
                label.setText(" ");
                return this;
            }

            Color stripe;
            Color textColor = TEXT_PRIMARY;
            Font font = FONT_BODY;

            if (value.startsWith("\uD83D\uDEA8")) stripe = ACCENT_ROSE;
            else if (value.startsWith("\uD83D\uDED2")) stripe = ACCENT_AMBER;
            else if (value.startsWith("\uD83D\uDCE6")) stripe = ACCENT_BLUE;
            else if (value.startsWith("\u26A0")) stripe = TEXT_SECONDARY;
            else if (value.startsWith("\u2705")) stripe = ACCENT_EMERALD;
            else if (value.startsWith("\uD83D\uDCCA")) {
                stripe = ACCENT_INDIGO;
                textColor = TEXT_SECONDARY;
                font = FONT_CAPTION_BOLD;
            } else {
                stripe = BORDER_SUBTLE;
            }

            Border colorBar = BorderFactory.createMatteBorder(0, 3, 0, 0, stripe);
            Border padding = new EmptyBorder(9, 11, 9, 12);
            setBorder(BorderFactory.createCompoundBorder(colorBar, padding));

            Color bg = isSelected
                    ? new Color(ACCENT_INDIGO.getRed(), ACCENT_INDIGO.getGreen(), ACCENT_INDIGO.getBlue(), 45)
                    : (index % 2 == 0 ? CARD_BG : CARD_BG_ALT);
            setBackground(bg);

            label.setForeground(textColor);
            label.setFont(font);
            label.setText(value);

            return this;
        }
    }

    // ---------- Custom chart panels ----------

    private static class BarChartPanel extends JPanel {
        private List<Map.Entry<String, Integer>> data = new ArrayList<>();

        BarChartPanel() {
            setPreferredSize(new Dimension(500, 300));
        }

        void setData(List<Map.Entry<String, Integer>> list) {
            this.data = list;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g0) {
            super.paintComponent(g0);
            Graphics2D g = (Graphics2D) g0;
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth(), h = getHeight();

            if (data == null || data.isEmpty()) {
                g.setColor(TEXT_SECONDARY);
                drawCenteredString(g, "No sales data yet", new Rectangle(0, 0, w, h), getFont().deriveFont(13f));
                return;
            }

            int maxBars = Math.min(8, data.size());
            int padding = 46;
            int topPad = 30;
            int bottomPad = 54;
            int barAreaW = w - padding * 2;
            int barW = Math.max(24, barAreaW / (maxBars * 2));
            int gap = barW;
            int maxVal = data.stream().limit(maxBars).mapToInt(Map.Entry::getValue).max().orElse(1);
            int baseY = h - bottomPad;
            int plotTop = topPad;
            int plotH = baseY - plotTop;

            g.setColor(new Color(BORDER_SUBTLE.getRed(), BORDER_SUBTLE.getGreen(), BORDER_SUBTLE.getBlue(), 90));
            for (int i = 1; i <= 3; i++) {
                int gy = baseY - (plotH * i / 4);
                g.drawLine(padding - 6, gy, w - padding + 6, gy);
            }
            g.drawLine(padding - 6, baseY, w - padding + 6, baseY);

            int x = padding;
            for (int i = 0; i < maxBars; i++) {
                Map.Entry<String, Integer> e = data.get(i);
                int val = e.getValue();
                double ratio = (double) val / (double) maxVal;
                int barH = (int) (plotH * ratio);
                int y = baseY - barH;

                GradientPaint gp = new GradientPaint(x, y, ACCENT_TEAL, x, baseY, ACCENT_INDIGO);
                g.setPaint(gp);
                g.fillRoundRect(x, y, barW, Math.max(barH, 3), 10, 10);

                g.setColor(TEXT_PRIMARY);
                Font valFont = getFont().deriveFont(Font.BOLD, 12f);
                g.setFont(valFont);
                drawCenteredString(g, String.valueOf(val), new Rectangle(x, y - 20, barW, 16), valFont);

                g.setColor(TEXT_SECONDARY);
                drawWrappedString(g, e.getKey(), x - 4, baseY + 16, barW + 8, 34, getFont().deriveFont(11f));

                x += barW + gap;
            }
        }
    }

    private static class PieChartPanel extends JPanel {
        private Map<String, Integer> data = new LinkedHashMap<>();

        PieChartPanel() {
            setPreferredSize(new Dimension(400, 300));
        }

        void setData(Map<String, Integer> d) {
            this.data = d;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g0) {
            super.paintComponent(g0);
            Graphics2D g = (Graphics2D) g0;
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth(), h = getHeight();

            if (data == null || data.isEmpty()) {
                g.setColor(TEXT_SECONDARY);
                drawCenteredString(g, "No category data yet", new Rectangle(0, 0, w, h), getFont().deriveFont(13f));
                return;
            }

            int total = data.values().stream().mapToInt(i -> i).sum();
            int size = Math.min(h - 40, (w * 55) / 100);
            int x = 20;
            int y = (h - size) / 2;
            int start = 0;
            int i = 0;

            Color[] palette = {ACCENT_INDIGO, ACCENT_TEAL, ACCENT_AMBER, ACCENT_ROSE, ACCENT_BLUE, ACCENT_EMERALD};

            for (Map.Entry<String, Integer> e : data.entrySet()) {
                double angle = 360.0 * e.getValue() / Math.max(1, total);
                g.setColor(palette[i % palette.length]);
                g.fill(new Arc2D.Double(x, y, size, size, start, angle + 0.5, Arc2D.PIE));
                start += (int) Math.round(angle);
                i++;
            }

            int holeSize = (int) (size * 0.58);
            int holeX = x + (size - holeSize) / 2;
            int holeY = y + (size - holeSize) / 2;
            g.setColor(CARD_BG);
            g.fillOval(holeX, holeY, holeSize, holeSize);

            g.setColor(TEXT_PRIMARY);
            Font bigFont = getFont().deriveFont(Font.BOLD, 20f);
            drawCenteredString(g, String.valueOf(total), new Rectangle(holeX, holeY - 8, holeSize, holeSize), bigFont);

            g.setColor(TEXT_SECONDARY);
            Font smallFont = getFont().deriveFont(11f);
            drawCenteredString(g, "units sold", new Rectangle(holeX, holeY + 16, holeSize, holeSize), smallFont);

            int lx = x + size + 24;
            int ly = y + 8;
            i = 0;
            for (Map.Entry<String, Integer> e : data.entrySet()) {
                double pct = 100.0 * e.getValue() / Math.max(1, total);
                g.setColor(palette[i % palette.length]);
                g.fillRoundRect(lx, ly + i * 32, 12, 12, 4, 4);

                g.setColor(TEXT_PRIMARY);
                g.setFont(getFont().deriveFont(Font.PLAIN, 12f));
                g.drawString(e.getKey(), lx + 20, ly + 11 + i * 32);

                g.setColor(TEXT_SECONDARY);
                g.setFont(getFont().deriveFont(10f));
                g.drawString(String.format("%.0f%% \u00B7 %d units", pct, e.getValue()), lx + 20, ly + 26 + i * 32);
                i++;
            }
        }
    }

    private static class ProductComparePanel extends JPanel {
        private String name = null;
        private int totalSold = 0;
        private int stock = 0;

        ProductComparePanel() {
            setPreferredSize(new Dimension(400, 300));
        }

        void setData(String name, int totalSold, int stock) {
            this.name = name;
            this.totalSold = totalSold;
            this.stock = stock;
            repaint();
        }

        void clear() {
            this.name = null;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g0) {
            super.paintComponent(g0);
            Graphics2D g = (Graphics2D) g0;
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth(), h = getHeight();

            if (name == null) {
                g.setColor(TEXT_SECONDARY);
                drawCenteredString(g, "No product selected", new Rectangle(0, 0, w, h), getFont().deriveFont(13f));
                return;
            }

            double forecast7 = totalSold * 7.0;
            int max = Math.max((int) forecast7, Math.max(totalSold, Math.max(stock, 1)));

            g.setColor(TEXT_PRIMARY);
            g.setFont(getFont().deriveFont(Font.BOLD, 16f));
            g.drawString(name, 4, 26);

            String daysOfStock = (totalSold == 0)
                    ? "Unlimited (no recent sales)"
                    : String.format("%.1f days of stock remaining at current pace", stock / (double) totalSold);
            g.setColor(TEXT_SECONDARY);
            g.setFont(getFont().deriveFont(11f));
            g.drawString(daysOfStock, 4, 44);

            String[] labels = {"TOTAL SOLD", "7-DAY FORECAST", "CURRENT STOCK"};
            int[] values = {totalSold, (int) forecast7, stock};
            Color[] colors = {ACCENT_TEAL, ACCENT_AMBER, ACCENT_BLUE};

            int rowH = 46;
            int startY = 74;
            int trackX = 4;
            int trackW = Math.max(60, w - 90);
            int trackH = 14;

            for (int i = 0; i < 3; i++) {
                int rowY = startY + i * rowH;

                g.setColor(TEXT_SECONDARY);
                g.setFont(getFont().deriveFont(Font.BOLD, 10f));
                g.drawString(labels[i], trackX, rowY);

                int ty = rowY + 8;
                g.setColor(BORDER_SUBTLE);
                g.fillRoundRect(trackX, ty, trackW, trackH, trackH, trackH);

                double ratio = Math.min(1.0, values[i] / (double) max);
                int fillW = Math.max(trackH, (int) (trackW * ratio));
                g.setColor(colors[i]);
                g.fillRoundRect(trackX, ty, fillW, trackH, trackH, trackH);

                g.setColor(TEXT_PRIMARY);
                g.setFont(getFont().deriveFont(Font.BOLD, 13f));
                g.drawString(String.valueOf(values[i]), trackX + trackW + 12, ty + trackH);
            }
        }
    }

    // --- main for quick testing ---
    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
        }
        SwingUtilities.invokeLater(() -> new SmartDashboardFrame().setVisible(true));
    }
}