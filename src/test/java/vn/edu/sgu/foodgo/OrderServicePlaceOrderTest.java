package vn.edu.sgu.foodgo;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import vn.edu.sgu.foodgo.domain.Dish;
import vn.edu.sgu.foodgo.domain.Order;
import vn.edu.sgu.foodgo.domain.OrderItem;
import vn.edu.sgu.foodgo.domain.OrderStatus;
import vn.edu.sgu.foodgo.exception.DishNotFoundException;
import vn.edu.sgu.foodgo.exception.InvalidOrderException;
import vn.edu.sgu.foodgo.repo.MenuRepository;
import vn.edu.sgu.foodgo.repo.NotificationService;
import vn.edu.sgu.foodgo.repo.OrderRepository;
import vn.edu.sgu.foodgo.repo.PaymentGateway;
import vn.edu.sgu.foodgo.service.OrderService;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderServicePlaceOrderTest {

    private static final Instant FIXED_INSTANT = Instant.parse("2026-12-01T01:00:00Z");
    private static final Clock FIXED_CLOCK = Clock.fixed(FIXED_INSTANT, ZoneOffset.UTC);

    @Mock
    private MenuRepository menuRepository;

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private PaymentGateway paymentGateway;

    @Mock
    private NotificationService notificationService;

    private OrderService orderService;

    @BeforeEach
    void setUp() {
        orderService = new OrderService(
            menuRepository,
            orderRepository,
            paymentGateway,
            notificationService,
            FIXED_CLOCK
        );
    }

    @Test
    @DisplayName("C2-01: Đơn hợp lệ (2x Phở bò + 1x Trà đá) -> lưu đơn với total=95000, status=PLACED, createdAt=Clock")
    void shouldPlaceValidOrderAndSaveWithCorrectFields() {
        when(menuRepository.findById("PHO_BO"))
            .thenReturn(Optional.of(new Dish("PHO_BO", "Phở bò", 45_000, true)));
        when(menuRepository.findById("TRA_DA"))
            .thenReturn(Optional.of(new Dish("TRA_DA", "Trà đá", 5_000, true)));
        when(orderRepository.save(any(Order.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));

        List<OrderItem> items = List.of(
            new OrderItem("PHO_BO", 2),
            new OrderItem("TRA_DA", 1)
        );

        Order result = orderService.placeOrder("KH01", items);

        ArgumentCaptor<Order> orderCaptor = ArgumentCaptor.forClass(Order.class);
        verify(orderRepository).save(orderCaptor.capture());

        Order savedOrder = orderCaptor.getValue();
        assertThat(savedOrder.getTotal()).isEqualTo(95_000L);
        assertThat(savedOrder.getStatus()).isEqualTo(OrderStatus.PLACED);
        assertThat(savedOrder.getCreatedAt()).isEqualTo(FIXED_INSTANT);
        assertThat(savedOrder.getCustomerId()).isEqualTo("KH01");
        assertThat(result).isSameAs(savedOrder);
    }

    @Test
    @DisplayName("C2-02: Một món không tồn tại -> DishNotFoundException và không gọi save")
    void shouldThrowDishNotFoundAndNeverSaveWhenDishMissing() {
        when(menuRepository.findById("KHONG_CO"))
            .thenReturn(Optional.empty());

        List<OrderItem> items = List.of(new OrderItem("KHONG_CO", 1));

        assertThatThrownBy(() -> orderService.placeOrder("KH01", items))
            .isInstanceOf(DishNotFoundException.class);

        verify(orderRepository, never()).save(any());
    }

    @Test
    @DisplayName("C2-03: Một món hết (available = false) -> InvalidOrderException và không lưu đơn")
    void shouldThrowInvalidOrderAndNeverSaveWhenDishUnavailable() {
        when(menuRepository.findById("PHO_BO"))
            .thenReturn(Optional.of(new Dish("PHO_BO", "Phở bò", 45_000, false)));

        List<OrderItem> items = List.of(new OrderItem("PHO_BO", 1));

        assertThatThrownBy(() -> orderService.placeOrder("KH01", items))
            .isInstanceOf(InvalidOrderException.class);

        verify(orderRepository, never()).save(any());
    }

    @Test
    @DisplayName("C2-04: Danh sách rỗng -> InvalidOrderException và không tương tác repository")
    void shouldThrowInvalidOrderAndNoRepoInteractionsWhenItemsEmpty() {
        assertThatThrownBy(() -> orderService.placeOrder("KH01", List.of()))
            .isInstanceOf(InvalidOrderException.class);

        verifyNoInteractions(menuRepository, orderRepository);
    }

    @Test
    @DisplayName("C2-05: Danh sách null hoặc số lượng <= 0 -> InvalidOrderException và không tương tác repository")
    void shouldThrowInvalidOrderWhenItemsNullOrQuantityNonPositive() {
        assertThatThrownBy(() -> orderService.placeOrder("KH01", null))
            .isInstanceOf(InvalidOrderException.class);

        assertThatThrownBy(() -> orderService.placeOrder("KH01", List.of(new OrderItem("PHO_BO", 0))))
            .isInstanceOf(InvalidOrderException.class);

        verifyNoInteractions(menuRepository, orderRepository);
    }
}
