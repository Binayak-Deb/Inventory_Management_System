import javax.swing.*;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.print.PageFormat;
import java.awt.print.Printable;
import java.awt.print.PrinterException;
import java.awt.print.PrinterJob;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;

public class ReceiptFrame extends JFrame implements Printable {

    private final JTextArea receiptArea;
    private final JButton printButton;
    private final JButton closeButton;
    private final String orderId;
    private final String date;
    private final List<String> items;
    private final double total;

    public ReceiptFrame(String orderId, List<String> items, double total) {
        this.orderId = orderId;
        this.items = items;
        this.total = total;
        this.date = new SimpleDateFormat("dd-MM-yyyy HH:mm:ss").format(new Date());

        setTitle("Invoice Receipt");
        setSize(500, 600);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setLayout(new BorderLayout());

        // Receipt text area
        receiptArea = new JTextArea();
        receiptArea.setFont(new Font("Monospaced", Font.PLAIN, 14));
        receiptArea.setEditable(false);
        generateReceiptText();

        JScrollPane scrollPane = new JScrollPane(receiptArea);

        // Buttons
        JPanel buttonPanel = new JPanel();
        printButton = new JButton("Print");
        closeButton = new JButton("Close");

        // Style buttons
        printButton.setBackground(new Color(34, 139, 34)); // Green
        printButton.setForeground(Color.WHITE);
        printButton.setFocusPainted(false);

        closeButton.setBackground(new Color(178, 34, 34)); // Red
        closeButton.setForeground(Color.WHITE);
        closeButton.setFocusPainted(false);

        buttonPanel.add(printButton);
        buttonPanel.add(closeButton);

        add(scrollPane, BorderLayout.CENTER);
        add(buttonPanel, BorderLayout.SOUTH);

        // Actions
        printButton.addActionListener(e -> printReceipt());
        closeButton.addActionListener(e -> dispose());

        setVisible(true);
    }

    private void generateReceiptText() {
        StringBuilder sb = new StringBuilder();
        sb.append("====================================\n");
        sb.append("            INVOICE RECEIPT          \n");
        sb.append("====================================\n");
        sb.append("Order ID: ").append(orderId).append("\n");
        sb.append("Date: ").append(date).append("\n");
        sb.append("------------------------------------\n");
        sb.append(String.format("%-15s %-5s %-7s %-7s\n", "Item", "Qty", "Price", "Subtotal"));
        sb.append("------------------------------------\n");

        for (String itemLine : items) {
            sb.append(itemLine).append("\n");
        }

        sb.append("------------------------------------\n");
        sb.append(String.format("Total Bill: $%.2f\n", total));
        sb.append("====================================\n");
        sb.append("   Thank you for your purchase!\n");
        sb.append("====================================\n");

        receiptArea.setText(sb.toString());
    }

    private void printReceipt() {
        PrinterJob job = PrinterJob.getPrinterJob();
        job.setPrintable(this);
        boolean doPrint = job.printDialog();
        if (doPrint) {
            try {
                job.print();
            } catch (PrinterException e) {
                JOptionPane.showMessageDialog(this, "Printing failed: " + e.getMessage());
            }
        }
    }

    @Override
    public int print(Graphics g, PageFormat pf, int pageIndex) throws PrinterException {
        if (pageIndex > 0) {
            return NO_SUCH_PAGE;
        }
        Graphics2D g2d = (Graphics2D) g;
        g2d.translate(pf.getImageableX(), pf.getImageableY());
        // Print only the receipt area for cleaner output
        receiptArea.printAll(g2d);
        return PAGE_EXISTS;
    }
}