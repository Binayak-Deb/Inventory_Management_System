import java.io.*;
import java.util.*;
import javax.swing.*;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class FileDatabase {
    private static final String CATEGORY_FILE = "data/categories.txt";
    private static final String ITEM_FILE = "data/items.txt";
    private static final String ORDER_FILE = "data/orders.txt";

    static {
        new File("data").mkdirs();
        try {
            new File(CATEGORY_FILE).createNewFile();
            new File(ITEM_FILE).createNewFile();
            new File(ORDER_FILE).createNewFile();
        } catch (IOException e) {
            JOptionPane.showMessageDialog(null, "File error: " + e.getMessage());
        }
    }

    // ---------------- Category ----------------
   public static void addCategory(String cat) {

    String sql = "INSERT INTO categories(category_name) VALUES (?)";

    try (Connection con = DBConnection.getConnection();
         PreparedStatement ps = con.prepareStatement(sql)) {

        ps.setString(1, cat);
        ps.executeUpdate();

    } catch (SQLException e) {

        JOptionPane.showMessageDialog(null,
                "Failed to add category.\n" + e.getMessage());

    }

}

   public static List<String> getCategories() {

    List<String> categories = new ArrayList<>();

    String sql = "SELECT category_name FROM categories ORDER BY category_name";

    try (Connection con = DBConnection.getConnection();
         PreparedStatement ps = con.prepareStatement(sql);
         ResultSet rs = ps.executeQuery()) {

        while (rs.next()) {

            categories.add(rs.getString("category_name"));

        }

    } catch (SQLException e) {

        JOptionPane.showMessageDialog(null,
                "Failed to load categories.\n" + e.getMessage());

    }

    return categories;

}

    // ---------------- Item ----------------
 public static void addItem(Item newItem) {

    String checkSql = "SELECT quantity FROM items WHERE category=? AND item_name=?";
    String updateSql = "UPDATE items SET quantity=?, price=? WHERE category=? AND item_name=?";
    String insertSql = "INSERT INTO items(category,item_name,price,quantity) VALUES(?,?,?,?)";

    try (Connection con = DBConnection.getConnection()) {

        // Check if the item already exists
        PreparedStatement check = con.prepareStatement(checkSql);
        check.setString(1, newItem.getCategory());
        check.setString(2, newItem.getName());

        ResultSet rs = check.executeQuery();

        if (rs.next()) {

            int newQuantity = rs.getInt("quantity") + newItem.getQuantity();

            PreparedStatement update = con.prepareStatement(updateSql);

            update.setInt(1, newQuantity);
            update.setDouble(2, newItem.getPrice());
            update.setString(3, newItem.getCategory());
            update.setString(4, newItem.getName());

            update.executeUpdate();

        } else {

            PreparedStatement insert = con.prepareStatement(insertSql);

            insert.setString(1, newItem.getCategory());
            insert.setString(2, newItem.getName());
            insert.setDouble(3, newItem.getPrice());
            insert.setInt(4, newItem.getQuantity());

            insert.executeUpdate();
        }

    } catch (SQLException e) {

        JOptionPane.showMessageDialog(null,
                "Failed to add item.\n" + e.getMessage());

    }
}

   public static List<Item> getItems() {

    List<Item> list = new ArrayList<>();

    String sql = "SELECT * FROM items ORDER BY category, item_name";

    try (Connection con = DBConnection.getConnection();
         PreparedStatement ps = con.prepareStatement(sql);
         ResultSet rs = ps.executeQuery()) {

        while (rs.next()) {

            Item item = new Item(
                    rs.getString("category"),
                    rs.getString("item_name"),
                    rs.getDouble("price"),
                    rs.getInt("quantity")
            );

            list.add(item);

        }

    } catch (SQLException e) {

        JOptionPane.showMessageDialog(null,
                "Failed to load items.\n" + e.getMessage());

    }

    return list;
}

  public static void updateItems(List<Item> items) {

    String deleteSQL = "DELETE FROM items";
    String insertSQL = "INSERT INTO items(category, item_name, price, quantity) VALUES (?, ?, ?, ?)";

    try (Connection con = DBConnection.getConnection()) {

        // Remove all existing records
        PreparedStatement deleteStmt = con.prepareStatement(deleteSQL);
        deleteStmt.executeUpdate();

        // Insert the updated list
        PreparedStatement insertStmt = con.prepareStatement(insertSQL);

        for (Item item : items) {

            insertStmt.setString(1, item.getCategory());
            insertStmt.setString(2, item.getName());
            insertStmt.setDouble(3, item.getPrice());
            insertStmt.setInt(4, item.getQuantity());

            insertStmt.executeUpdate();
        }

    } catch (SQLException e) {

        JOptionPane.showMessageDialog(null,
                "Failed to update items.\n" + e.getMessage());

    }
}

  public static boolean placeOrder(String itemName, int quantity) {

    String selectSQL = "SELECT quantity FROM items WHERE item_name = ?";
    String updateSQL = "UPDATE items SET quantity = ? WHERE item_name = ?";

    try (Connection con = DBConnection.getConnection()) {

        PreparedStatement selectStmt = con.prepareStatement(selectSQL);
        selectStmt.setString(1, itemName);

        ResultSet rs = selectStmt.executeQuery();

        if (rs.next()) {

            int currentQuantity = rs.getInt("quantity");

            if (currentQuantity >= quantity) {

                int remainingQuantity = currentQuantity - quantity;

                PreparedStatement updateStmt = con.prepareStatement(updateSQL);

                updateStmt.setInt(1, remainingQuantity);
                updateStmt.setString(2, itemName);

                updateStmt.executeUpdate();

                return true;

            } else {

                JOptionPane.showMessageDialog(null,
                        "Not enough stock for: " + itemName);

                return false;
            }

        } else {

            JOptionPane.showMessageDialog(null,
                    "Item not found: " + itemName);

            return false;

        }

    } catch (SQLException e) {

        JOptionPane.showMessageDialog(null,
                "Database Error:\n" + e.getMessage());

        return false;
    }
}

   public static void deleteItem(String itemName) {

    String sql = "DELETE FROM items WHERE item_name = ?";

    try (Connection con = DBConnection.getConnection();
         PreparedStatement ps = con.prepareStatement(sql)) {

        ps.setString(1, itemName);

        int rows = ps.executeUpdate();

        if (rows == 0) {
            JOptionPane.showMessageDialog(null,
                    "Item not found.");
        }

    } catch (SQLException e) {

        JOptionPane.showMessageDialog(null,
                "Failed to delete item.\n" + e.getMessage());

    }

}

    public static void saveItems(List<Item> itemList) {
        updateItems(itemList);
    }

    // ---------------- Order ----------------
    public static void addOrder(String orderText) {

    String sql = "INSERT INTO orders(order_details) VALUES (?)";

    try (Connection con = DBConnection.getConnection();
         PreparedStatement ps = con.prepareStatement(sql)) {

        ps.setString(1, orderText);

        ps.executeUpdate();

    } catch (SQLException e) {

        JOptionPane.showMessageDialog(null,
                "Failed to save order.\n" + e.getMessage());

    }

}

   public static List<String> getOrders() {

    List<String> orders = new ArrayList<>();

    String sql = "SELECT order_details FROM orders ORDER BY order_id DESC";

    try (Connection con = DBConnection.getConnection();
         PreparedStatement ps = con.prepareStatement(sql);
         ResultSet rs = ps.executeQuery()) {

        while (rs.next()) {

            orders.add(rs.getString("order_details"));

        }

    } catch (SQLException e) {

        JOptionPane.showMessageDialog(null,
                "Failed to load orders.\n" + e.getMessage());

    }

    return orders;

}

    // ---------------- Utility ----------------
    private static List<String> readLines(String filename) {
        List<String> lines = new ArrayList<>();
        try (BufferedReader br = new BufferedReader(new FileReader(filename))) {
            String line;
            while ((line = br.readLine()) != null)
                lines.add(line);
        } catch (IOException e) {
            JOptionPane.showMessageDialog(null, "Failed to read file: " + filename);
        }
        return lines;
    }

  public static void resetAllData() {

    try (Connection con = DBConnection.getConnection()) {

        con.prepareStatement("DELETE FROM orders").executeUpdate();
        con.prepareStatement("DELETE FROM items").executeUpdate();
        con.prepareStatement("DELETE FROM categories").executeUpdate();

    } catch (SQLException e) {

        JOptionPane.showMessageDialog(null,
                "Failed to reset data.\n" + e.getMessage());

    }

}

    // Optional placeholders
    static Map<String, List<String>> getOrdersByCategory() {
        throw new UnsupportedOperationException("Not supported yet.");
    }

    static void saveOrder(String toString) {
        throw new UnsupportedOperationException("Not supported yet.");
    }
}
