package vn.edu.sgu.foodgo.service;

import vn.edu.sgu.foodgo.domain.*;
import vn.edu.sgu.foodgo.exception.*;
import vn.edu.sgu.foodgo.repo.*;
import java.time.*;
import java.util.List;

public class OrderService {
    private final MenuRepository menuRepository;
    private final OrderRepository orderRepository;
    private final PaymentGateway paymentGateway;
    private final NotificationService notificationService;
    private final Clock clock;

    public OrderService(MenuRepository menuRepository, OrderRepository orderRepository,
                        PaymentGateway paymentGateway, NotificationService notificationService, Clock clock) {
        this.menuRepository = menuRepository;
        this.orderRepository = orderRepository;
        this.paymentGateway = paymentGateway;
        this.notificationService = notificationService;
        this.clock = clock;
    }

    public Order placeOrder(String customerId, List<OrderItem> items) {
        if (items == null || items.isEmpty()) throw new InvalidOrderException("Đơn rỗng");
        for (OrderItem it : items)
            if (it.quantity() <= 0) throw new InvalidOrderException("Số lượng không hợp lệ: " + it.dishId());
        long total = 0;
        for (OrderItem it : items) {
            Dish d = menuRepository.findById(it.dishId())
                .orElseThrow(() -> new DishNotFoundException(it.dishId()));
            if (!d.available()) throw new InvalidOrderException("Món đã hết: " + d.name());
            total += d.price() * it.quantity();
        }
        Order o = new Order(null, customerId, items, total, OrderStatus.PLACED, clock.instant());
        return orderRepository.save(o);
    }

    public void cancel(String orderId) {
        Order order = orderRepository.findById(orderId)
            .orElseThrow(() -> new OrderNotFoundException(orderId));
        if (order.getStatus() != OrderStatus.PLACED)
            throw new CancelNotAllowedException("Trạng thái " + order.getStatus());
        Instant deadline = order.getCreatedAt().plus(Duration.ofMinutes(5));
        // Lỗi 1 (đã sửa): chỉ từ chối khi quá 5 phút (isAfter), đúng mốc 5 phút vẫn cho hủy
        if (clock.instant().isAfter(deadline))
            throw new CancelNotAllowedException("Quá thời gian hủy");
        try {
            paymentGateway.refund(orderId, order.getTotal());
            order.setStatus(OrderStatus.CANCELLED);
            orderRepository.save(order);
            notificationService.send(order.getCustomerId(), "Đơn " + orderId + " đã hủy");
        } catch (PaymentException e) {
            order.setStatus(OrderStatus.REFUND_PENDING);
            // Lỗi 2 (đã sửa): phải lưu trạng thái REFUND_PENDING xuống repository trước khi gửi thông báo
            orderRepository.save(order);
            notificationService.send(order.getCustomerId(), "Đơn " + orderId + " chờ hoàn tiền");
        }
    }
}
