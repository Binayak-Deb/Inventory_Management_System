import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;

public class OrderFrame extends JFrame {
    private JComboBox<String> itemBox;
    private JTextField qtyField;

    public OrderFrame() {
        setTitle("Place Order");
        setSize(450, 300);
        setLayout(null);
        setLocationRelativeTo(null);
        getContentPane().setBackground(new Color(245, 255, 250));

        JLabel itemLabel = new JLabel("Select Item:");
        itemLabel.setBounds(30, 30, 120, 25);
        add(itemLabel);

        itemBox = new JComboBox<>();
        for (Item item : FileDatabase.getItems()) {
            itemBox.addItem(item.getName());
        }
        itemBox.setBounds(150, 30, 220, 25);
        add(itemBox);

        JLabel qtyLabel = new JLabel("Quantity:");
        qtyLabel.setBounds(30, 80, 120, 25);
        add(qtyLabel);

        qtyField = new JTextField();
        qtyField.setBounds(150, 80, 220, 25);
        add(qtyField);

        JButton orderBtn = new JButton("Place Order");
        orderBtn.setBounds(150, 140, 140, 30);
        add(orderBtn);

        orderBtn.addActionListener((ActionEvent e) -> {
            try {
                String itemName = (String) itemBox.getSelectedItem();
                int quantity = Integer.parseInt(qtyField.getText());
                boolean success = FileDatabase.placeOrder(itemName, quantity);
                if (success) {
                    JOptionPane.showMessageDialog(OrderFrame.this, "Order Placed Successfully!");
                    dispose();
                } else {
                    JOptionPane.showMessageDialog(OrderFrame.this, "Not enough stock!");
                }
            } catch (HeadlessException | NumberFormatException ex) {
                JOptionPane.showMessageDialog(OrderFrame.this, "Enter valid quantity");
            }
        });
    }
}
