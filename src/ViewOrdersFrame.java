import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * ViewOrdersFrame - organized, professional order history view (light theme
 * with blue accent touches).
 *
 * FileDatabase.getOrders() returns one STRING PER ORDER, where each string
 * is a multi-line receipt: several "Name xQty = $Subtotal" lines followed by
 * a "Total: $X" line. Each receipt is parsed and rendered as a proper
 * itemized order card - item name, quantity, subtotal per line, and a
 * highlighted total - inside a scrollable list.
 */
public class ViewOrdersFrame extends JFrame {

    // ---------- Theme (light, blue accents) ----------
    private static final Color BG_TOP = new Color(240, 246, 255);
    private static final Color BG_BOTTOM = new Color(224, 235, 252);
    private static final Color CARD_BG = new Color(255, 255, 255);
    private static final Color CARD_BG_ALT = new Color(233, 241, 253);
    private static final Color BORDER_SUBTLE = new Color(213, 226, 245);
    private static final Color TEXT_PRIMARY = new Color(30, 41, 59);
    private static final Color TEXT_SECONDARY = new Color(100, 116, 139);
    private static final Color ACCENT_BLUE = new Color(37, 99, 235);
    private static final Color ACCENT_BLUE_SOFT = new Color(219, 234, 254);
    private static final Color ACCENT_TEAL = new Color(13, 148, 136);

    private static final Font FONT_TITLE = new Font("Segoe UI", Font.BOLD, 26);
    private static final Font FONT_SUBTITLE = new Font("Segoe UI", Font.PLAIN, 13);
    private static final Font FONT_ORDER_NUM = new Font("Segoe UI", Font.BOLD, 15);
    private static final Font FONT_META = new Font("Segoe UI", Font.PLAIN, 11);
    private static final Font FONT_META_BOLD = new Font("Segoe UI", Font.BOLD, 11);
    private static final Font FONT_ITEM_NAME = new Font("Segoe UI", Font.PLAIN, 13);
    private static final Font FONT_ITEM_QTY = new Font("Segoe UI", Font.PLAIN, 11);
    private static final Font FONT_ITEM_AMOUNT = new Font("Segoe UI", Font.BOLD, 13);
    private static final Font FONT_TOTAL_LABEL = new Font("Segoe UI", Font.BOLD, 11);
    private static final Font FONT_TOTAL_AMOUNT = new Font("Segoe UI", Font.BOLD, 18);
    private static final Font FONT_EMPTY = new Font("Segoe UI", Font.PLAIN, 14);

    // "Name xQty = $Subtotal"
    private static final Pattern ITEM_LINE =
            Pattern.compile("^\\s*(.+?)\\s+x(\\d+)\\s*=\\s*\\$?([0-9.,]+)\\s*$", Pattern.CASE_INSENSITIVE);
    // "Total: $X" / "Total $X" / "Total = $X"
    private static final Pattern TOTAL_LINE =
            Pattern.compile("^\\s*total\\s*[:=\\-]?\\s*\\$?([0-9.,]+)\\s*$", Pattern.CASE_INSENSITIVE);

    private final JPanel ordersPanel = new JPanel();
    private final JLabel countBadge = new JLabel("0 orders");

    public ViewOrdersFrame() {
        setTitle("Order History");
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setSize(920, 680);
        setMinimumSize(new Dimension(680, 480));
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout(16, 16)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g;
                GradientPaint gp = new GradientPaint(0, 0, BG_TOP, getWidth(), getHeight(), BG_BOTTOM);
                g2.setPaint(gp);
                g2.fillRect(0, 0, getWidth(), getHeight());
            }
        };
        root.setBorder(new EmptyBorder(22, 26, 22, 26));
        setContentPane(root);

        root.add(buildHeader(), BorderLayout.NORTH);

        ordersPanel.setLayout(new BoxLayout(ordersPanel, BoxLayout.Y_AXIS));
        ordersPanel.setOpaque(false);

        JScrollPane scroll = new JScrollPane(ordersPanel);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        root.add(scroll, BorderLayout.CENTER);

        loadOrders();
    }

    private JPanel buildHeader() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setOpaque(false);
        bar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 0, 0, BORDER_SUBTLE),
                new EmptyBorder(0, 0, 16, 0)));

        JPanel titleBlock = new JPanel();
        titleBlock.setOpaque(false);
        titleBlock.setLayout(new BoxLayout(titleBlock, BoxLayout.Y_AXIS));

        JPanel titleRow = new JPanel();
        titleRow.setOpaque(false);
        titleRow.setLayout(new BoxLayout(titleRow, BoxLayout.X_AXIS));
        titleRow.setAlignmentX(Component.LEFT_ALIGNMENT);

        // small blue accent chip beside the title
        JLabel iconChip = new JLabel("\uD83E\uDDFE");
        iconChip.setFont(iconChip.getFont().deriveFont(18f));
        iconChip.setOpaque(true);
        iconChip.setBackground(ACCENT_BLUE_SOFT);
        iconChip.setForeground(ACCENT_BLUE);
        iconChip.setBorder(new EmptyBorder(6, 9, 6, 9));
        iconChip.setAlignmentY(Component.CENTER_ALIGNMENT);

        JLabel title = new JLabel("Order History");
        title.setFont(FONT_TITLE);
        title.setForeground(TEXT_PRIMARY);
        title.setBorder(new EmptyBorder(0, 10, 0, 0));

        titleRow.add(iconChip);
        titleRow.add(title);

        JLabel subtitle = new JLabel("Every completed transaction, itemized");
        subtitle.setFont(FONT_SUBTITLE);
        subtitle.setForeground(TEXT_SECONDARY);
        subtitle.setBorder(new EmptyBorder(6, 2, 0, 0));

        titleBlock.add(titleRow);
        titleBlock.add(Box.createVerticalStrut(2));
        titleBlock.add(subtitle);
        bar.add(titleBlock, BorderLayout.WEST);

        // count badge as a soft blue pill
        countBadge.setFont(FONT_META_BOLD);
        countBadge.setForeground(ACCENT_BLUE);
        countBadge.setOpaque(true);
        countBadge.setBackground(ACCENT_BLUE_SOFT);
        countBadge.setBorder(new EmptyBorder(6, 12, 6, 12));

        JPanel badgeWrap = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        badgeWrap.setOpaque(false);
        badgeWrap.add(countBadge);
        bar.add(badgeWrap, BorderLayout.EAST);

        return bar;
    }

    private void loadOrders() {
        ordersPanel.removeAll();

        List<String> orders = FileDatabase.getOrders();
        if (orders == null) orders = new ArrayList<>();

        if (orders.isEmpty()) {
            countBadge.setText("0 orders");
            ordersPanel.add(buildEmptyState());
        } else {
            countBadge.setText(orders.size() + (orders.size() == 1 ? " order" : " orders"));

            // Show most recent first, but keep chronological order numbers.
            List<String> newestFirst = new ArrayList<>(orders);
            Collections.reverse(newestFirst);
            int total = orders.size();

            for (int i = 0; i < newestFirst.size(); i++) {
                int orderNumber = total - i;
                ordersPanel.add(new OrderCard(orderNumber, newestFirst.get(i)));
                ordersPanel.add(Box.createVerticalStrut(14));
            }
        }

        ordersPanel.revalidate();
        ordersPanel.repaint();
    }

    private JPanel buildEmptyState() {
        JPanel wrap = new JPanel(new GridBagLayout());
        wrap.setOpaque(false);
        wrap.setPreferredSize(new Dimension(10, 300));

        JPanel inner = new JPanel();
        inner.setOpaque(false);
        inner.setLayout(new BoxLayout(inner, BoxLayout.Y_AXIS));

        JLabel icon = new JLabel("\uD83E\uDDFE");
        icon.setFont(icon.getFont().deriveFont(40f));
        icon.setForeground(ACCENT_BLUE);
        icon.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel msg = new JLabel("No orders yet");
        msg.setFont(FONT_EMPTY);
        msg.setForeground(TEXT_SECONDARY);
        msg.setAlignmentX(Component.CENTER_ALIGNMENT);

        inner.add(icon);
        inner.add(Box.createVerticalStrut(10));
        inner.add(msg);

        wrap.add(inner);
        return wrap;
    }

    // ---------- design helpers ----------
    private static String spaced(String s) {
        StringBuilder sb = new StringBuilder();
        String up = s.toUpperCase();
        for (int i = 0; i < up.length(); i++) {
            sb.append(up.charAt(i));
            if (i < up.length() - 1) sb.append(' ');
        }
        return sb.toString();
    }

    /** A single parsed order, rendered as a rounded card: header, items, total. */
    private static class OrderCard extends JPanel {
        OrderCard(int orderNumber, String rawOrderText) {
            setOpaque(false);
            setLayout(new BorderLayout());
            setAlignmentX(Component.LEFT_ALIGNMENT);
            setMaximumSize(new Dimension(Integer.MAX_VALUE, Short.MAX_VALUE));

            Card card = new Card(CARD_BG, 16);
            card.setLayout(new BorderLayout());

            List<String[]> items = new ArrayList<>(); // {name, qty, amount}
            String totalAmount = null;

            String[] rawLines = rawOrderText == null ? new String[0] : rawOrderText.split("\\r?\\n");
            for (String raw : rawLines) {
                String line = raw == null ? "" : raw.trim();
                if (line.isEmpty()) continue;

                Matcher tm = TOTAL_LINE.matcher(line);
                if (tm.matches()) {
                    totalAmount = tm.group(1);
                    continue;
                }

                Matcher im = ITEM_LINE.matcher(line);
                if (im.matches()) {
                    items.add(new String[]{im.group(1).trim(), im.group(2), im.group(3)});
                } else {
                    // fallback: show the raw line as-is so nothing is silently lost
                    items.add(new String[]{line, null, null});
                }
            }

            // ---- header ----
            JPanel header = new JPanel(new BorderLayout());
            header.setOpaque(false);
            header.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 4, 0, 0, ACCENT_BLUE),
                    new EmptyBorder(14, 14, 10, 18)));

            JLabel orderLbl = new JLabel("Order #" + orderNumber);
            orderLbl.setFont(FONT_ORDER_NUM);
            orderLbl.setForeground(TEXT_PRIMARY);
            header.add(orderLbl, BorderLayout.WEST);

            JLabel countLbl = new JLabel(items.size() + (items.size() == 1 ? " item" : " items"));
            countLbl.setFont(FONT_META);
            countLbl.setForeground(ACCENT_BLUE);
            countLbl.setOpaque(true);
            countLbl.setBackground(ACCENT_BLUE_SOFT);
            countLbl.setBorder(new EmptyBorder(3, 9, 3, 9));
            header.add(countLbl, BorderLayout.EAST);

            card.add(header, BorderLayout.NORTH);

            // ---- items ----
            JPanel itemsPanel = new JPanel();
            itemsPanel.setOpaque(false);
            itemsPanel.setLayout(new BoxLayout(itemsPanel, BoxLayout.Y_AXIS));
            itemsPanel.setBorder(new EmptyBorder(2, 18, 8, 18));

            for (String[] it : items) {
                itemsPanel.add(buildItemRow(it[0], it[1], it[2]));
            }

            card.add(itemsPanel, BorderLayout.CENTER);

            // ---- total ----
            JPanel totalRow = new JPanel(new BorderLayout());
            totalRow.setOpaque(false);
            totalRow.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(1, 0, 0, 0, BORDER_SUBTLE),
                    new EmptyBorder(10, 18, 14, 18)));

            JLabel totalLabel = new JLabel(spaced("Total"));
            totalLabel.setFont(FONT_TOTAL_LABEL);
            totalLabel.setForeground(TEXT_SECONDARY);
            totalRow.add(totalLabel, BorderLayout.WEST);

            JLabel totalValue = new JLabel(totalAmount != null ? ("$" + totalAmount) : "\u2014");
            totalValue.setFont(FONT_TOTAL_AMOUNT);
            totalValue.setForeground(ACCENT_TEAL);
            totalRow.add(totalValue, BorderLayout.EAST);

            card.add(totalRow, BorderLayout.SOUTH);

            add(card, BorderLayout.CENTER);
        }

        private JPanel buildItemRow(String name, String qty, String amount) {
            JPanel row = new JPanel(new BorderLayout(10, 0));
            row.setOpaque(false);
            row.setBorder(new EmptyBorder(6, 0, 6, 0));

            JLabel nameLbl = new JLabel(name);
            nameLbl.setFont(FONT_ITEM_NAME);
            nameLbl.setForeground(TEXT_PRIMARY);
            row.add(nameLbl, BorderLayout.WEST);

            if (qty != null && amount != null) {
                JPanel rightWrap = new JPanel();
                rightWrap.setOpaque(false);
                rightWrap.setLayout(new BoxLayout(rightWrap, BoxLayout.X_AXIS));

                JLabel qtyChip = new JLabel(" \u00D7" + qty + " ");
                qtyChip.setFont(FONT_ITEM_QTY);
                qtyChip.setForeground(ACCENT_BLUE);
                qtyChip.setOpaque(true);
                qtyChip.setBackground(ACCENT_BLUE_SOFT);
                qtyChip.setBorder(new EmptyBorder(2, 6, 2, 6));

                JLabel amountLbl = new JLabel("$" + amount);
                amountLbl.setFont(FONT_ITEM_AMOUNT);
                amountLbl.setForeground(TEXT_PRIMARY);
                amountLbl.setBorder(new EmptyBorder(0, 10, 0, 0));

                rightWrap.add(qtyChip);
                rightWrap.add(amountLbl);
                row.add(rightWrap, BorderLayout.EAST);
            }

            return row;
        }
    }

    /** Rounded card with a soft drop shadow and a subtle blue-tinted border. */
    private static class Card extends JPanel {
        private final Color bg;
        private final int radius;

        Card(Color bg, int radius) {
            this.bg = bg;
            this.radius = radius;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth() - 6, h = getHeight() - 6;

            for (int i = 4; i > 0; i--) {
                g2.setColor(new Color(37, 99, 235, 7));
                g2.fillRoundRect(3, 4 + i, w, h, radius, radius);
            }

            g2.setColor(bg);
            g2.fillRoundRect(0, 0, w, h, radius, radius);

            g2.setColor(BORDER_SUBTLE);
            g2.drawRoundRect(0, 0, w - 1, h - 1, radius, radius);
            g2.dispose();

            super.paintComponent(g);
        }
    }

    // --- main for quick testing ---
    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
        }
        SwingUtilities.invokeLater(() -> new ViewOrdersFrame().setVisible(true));
    }
}