public class Order {
    private final Item item;
    private final int quantity;

    public Order(Item item, int quantity) {
        this.item = item;
        this.quantity = quantity;
    }

    public Item getItem() { return item; }
    public int getQuantity() { return quantity; }

    @Override
    public String toString() {
        return String.format("%s x%d - $%.2f", item.getName(), quantity, item.getPrice() * quantity);
    }
}
