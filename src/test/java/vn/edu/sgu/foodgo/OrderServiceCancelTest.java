package vn.edu.sgu.foodgo;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import vn.edu.sgu.foodgo.domain.Order;
import vn.edu.sgu.foodgo.domain.OrderItem;
import vn.edu.sgu.foodgo.domain.OrderStatus;
import vn.edu.sgu.foodgo.exception.CancelNotAllowedException;
import vn.edu.sgu.foodgo.exception.OrderNotFoundException;
import vn.edu.sgu.foodgo.exception.PaymentException;
import vn.edu.sgu.foodgo.repo.MenuRepository;
import vn.edu.sgu.foodgo.repo.NotificationService;
import vn.edu.sgu.foodgo.repo.OrderRepository;
import vn.edu.sgu.foodgo.repo.PaymentGateway;
import vn.edu.sgu.foodgo.service.OrderService;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

/**
 * CÂU 4 – Mock test tìm lỗi: OrderService.cancel (2đ)
 * Yêu cầu đề bài:
 * - Code gốc của OrderService.cancel có 2 lỗi. Phải viết test theo đặc tả để chạy lộ lỗi, sau đó sửa code cho xanh hết.
 * - Đặc tả:
 *   1. Không tìm thấy đơn -> OrderNotFoundException.
 *   2. Trạng thái khác PLACED -> CancelNotAllowedException, không gọi PaymentGateway.
 *   3. Hủy hợp lệ khi clock.instant() <= createdAt + 5 phút (đúng 5 phút vẫn hủy được); quá 5 phút -> CancelNotAllowedException.
 *   4. Thành công: refund(orderId, total) trước -> đặt CANCELLED -> save(order) -> send(customerId, ...).
 *   5. Nếu refund ném PaymentException -> đặt REFUND_PENDING -> vẫn save(order) và send(...) -> không ném lỗi ra ngoài.
 * - Hai lỗi đã phát hiện trong code gốc:
 *   + Lỗi 1 (lộ ở C4-02): dòng 46 dùng `!clock.instant().isBefore(deadline)` nên đúng 5 phút bị từ chối -> sửa thành `isAfter(deadline)`.
 *   + Lỗi 2 (lộ ở C4-05): nhánh catch (PaymentException) quên gọi `orderRepository.save(order)` -> bổ sung save(order).
 */
@ExtendWith(MockitoExtension.class)
class OrderServiceCancelTest {

    private static final Instant NOW = Instant.parse("2026-12-01T01:00:00Z");
    private static final Clock FIXED_CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);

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

    private Order sampleOrder(OrderStatus status, Instant createdAt) {
        return new Order(
            "ORD-1",
            "KH01",
            List.of(new OrderItem("PHO_BO", 2)),
            90_000L,
            status,
            createdAt
        );
    }

    // C4-01: Hủy hợp lệ sau 2 phút.
    // Dùng InOrder để ép đúng thứ tự gọi hàm: paymentGateway.refund -> orderRepository.save -> notificationService.send.
    // Dùng ArgumentCaptor<Order> xác nhận đơn lưu xuống có trạng thái CANCELLED.
    @Test
    @DisplayName("C4-01: Hủy sau 2 phút -> đúng thứ tự refund -> save -> send, trạng thái CANCELLED")
    void shouldCancelOrderInCorrectOrderWithinTimeWindow() {
        Order order = sampleOrder(OrderStatus.PLACED, NOW.minus(Duration.ofMinutes(2)));
        when(orderRepository.findById("ORD-1")).thenReturn(Optional.of(order));

        orderService.cancel("ORD-1");

        ArgumentCaptor<Order> orderCaptor = ArgumentCaptor.forClass(Order.class);
        InOrder inOrder = inOrder(paymentGateway, orderRepository, notificationService);
        inOrder.verify(paymentGateway).refund("ORD-1", 90_000L);
        inOrder.verify(orderRepository).save(orderCaptor.capture());
        inOrder.verify(notificationService).send(eq("KH01"), anyString());

        assertThat(orderCaptor.getValue().getStatus()).isEqualTo(OrderStatus.CANCELLED);
    }

    // C4-02: Biên thời gian đúng 5 phút (createdAt = NOW - 5 phút).
    // Test này FAIL trước khi sửa do code gốc viết `!clock.instant().isBefore(deadline)` thay vì `isAfter(deadline)`.
    @Test
    @DisplayName("C4-02: Hủy đúng 5 phút -> vẫn hủy thành công")
    void shouldAllowCancelAtExactFiveMinuteBoundary() {
        Order order = sampleOrder(OrderStatus.PLACED, NOW.minus(Duration.ofMinutes(5)));
        when(orderRepository.findById("ORD-1")).thenReturn(Optional.of(order));

        orderService.cancel("ORD-1");

        ArgumentCaptor<Order> orderCaptor = ArgumentCaptor.forClass(Order.class);
        verify(paymentGateway).refund("ORD-1", 90_000L);
        verify(orderRepository).save(orderCaptor.capture());
        verify(notificationService).send(eq("KH01"), anyString());
        assertThat(orderCaptor.getValue().getStatus()).isEqualTo(OrderStatus.CANCELLED);
    }

    // C4-03: Quá hạn 1 giây (5 phút 1 giây) -> ném CancelNotAllowedException và không hoàn tiền (verifyNoInteractions).
    @Test
    @DisplayName("C4-03: Hủy sau 5 phút 1 giây -> CancelNotAllowedException và không gọi PaymentGateway")
    void shouldRejectCancelAfterFiveMinutesAndOneSecond() {
        Order order = sampleOrder(OrderStatus.PLACED, NOW.minus(Duration.ofMinutes(5).plusSeconds(1)));
        when(orderRepository.findById("ORD-1")).thenReturn(Optional.of(order));

        assertThatThrownBy(() -> orderService.cancel("ORD-1"))
            .isInstanceOf(CancelNotAllowedException.class);

        verifyNoInteractions(paymentGateway);
    }

    // C4-04: Đơn đang giao (DELIVERING != PLACED) -> bị từ chối hủy và không gọi PaymentGateway.
    @Test
    @DisplayName("C4-04: Đơn đang DELIVERING -> CancelNotAllowedException và không hoàn tiền")
    void shouldRejectCancelWhenOrderIsDelivering() {
        Order order = sampleOrder(OrderStatus.DELIVERING, NOW.minus(Duration.ofMinutes(1)));
        when(orderRepository.findById("ORD-1")).thenReturn(Optional.of(order));

        assertThatThrownBy(() -> orderService.cancel("ORD-1"))
            .isInstanceOf(CancelNotAllowedException.class);

        verifyNoInteractions(paymentGateway);
    }

    // C4-05: Cổng thanh toán lỗi khi refund (dùng doThrow cho hàm void).
    // Đơn phải được lưu với trạng thái REFUND_PENDING và vẫn gửi thông báo cho khách, không văng exception ra ngoài.
    // Test này FAIL trước khi sửa vì nhánh catch trong code gốc thiếu `orderRepository.save(order)`.
    // Kết thúc bằng verifyNoMoreInteractions(...) để chắc chắn không có lời gọi thừa nào tới các mock.
    @Test
    @DisplayName("C4-05: refund ném PaymentException -> lưu REFUND_PENDING, gửi thông báo, verifyNoMoreInteractions")
    void shouldSaveRefundPendingAndNotifyWhenRefundFails() {
        Order order = sampleOrder(OrderStatus.PLACED, NOW.minus(Duration.ofMinutes(2)));
        when(orderRepository.findById("ORD-1")).thenReturn(Optional.of(order));
        doThrow(new PaymentException("Lỗi cổng thanh toán"))
            .when(paymentGateway).refund("ORD-1", 90_000L);

        orderService.cancel("ORD-1");

        verify(orderRepository).findById("ORD-1");
        verify(paymentGateway).refund("ORD-1", 90_000L);

        ArgumentCaptor<Order> orderCaptor = ArgumentCaptor.forClass(Order.class);
        verify(orderRepository).save(orderCaptor.capture());
        assertThat(orderCaptor.getValue().getStatus()).isEqualTo(OrderStatus.REFUND_PENDING);

        verify(notificationService).send(eq("KH01"), anyString());
        verifyNoMoreInteractions(orderRepository, paymentGateway, notificationService);
    }

    // C4-06: Đơn không tồn tại -> ném OrderNotFoundException, không đụng PaymentGateway và NotificationService.
    @Test
    @DisplayName("C4-06: Không tìm thấy đơn -> OrderNotFoundException và không gọi PaymentGateway")
    void shouldThrowOrderNotFoundWhenOrderMissing() {
        when(orderRepository.findById("ORD-404")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> orderService.cancel("ORD-404"))
            .isInstanceOf(OrderNotFoundException.class);

        verifyNoInteractions(paymentGateway, notificationService);
    }
}
