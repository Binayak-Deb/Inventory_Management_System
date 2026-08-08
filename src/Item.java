public class Item {
    private final String category;
    private final String name;
    private double price; // removed final
    private int quantity;

    public Item(String category, String name, double price, int quantity) {
        this.category = category;
        this.name = name;
        this.price = price;
        this.quantity = quantity;
    }

    public String getCategory() { return category; }
    public String getName() { return name; }
    public double getPrice() { return price; }
    public int getQuantity() { return quantity; }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public void setPrice(double newPrice) {
        this.price = newPrice;
    }

    public String toFileString() {
        return category + "," + name + "," + price + "," + quantity;
    }

    public static Item fromFileString(String line) {
        String[] parts = line.split(",");
        return new Item(parts[0], parts[1], Double.parseDouble(parts[2]), Integer.parseInt(parts[3]));
    }
}
