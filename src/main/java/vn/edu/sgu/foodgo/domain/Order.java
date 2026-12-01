package vn.edu.sgu.foodgo.domain;
import java.time.Instant;
import java.util.List;
public class Order {
    private String id;
    private String customerId;
    private List<OrderItem> items;
    private long total;
    private OrderStatus status;
    private Instant createdAt;
    public Order() {}
    public Order(String id, String customerId, List<OrderItem> items, long total, OrderStatus status, Instant createdAt) {
        this.id = id; this.customerId = customerId; this.items = items; this.total = total; this.status = status; this.createdAt = createdAt;
    }
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getCustomerId() { return customerId; }
    public void setCustomerId(String customerId) { this.customerId = customerId; }
    public List<OrderItem> getItems() { return items; }
    public void setItems(List<OrderItem> items) { this.items = items; }
    public long getTotal() { return total; }
    public void setTotal(long total) { this.total = total; }
    public OrderStatus getStatus() { return status; }
    public void setStatus(OrderStatus status) { this.status = status; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
