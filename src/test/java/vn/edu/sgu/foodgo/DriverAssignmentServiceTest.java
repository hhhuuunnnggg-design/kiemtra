package vn.edu.sgu.foodgo;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import vn.edu.sgu.foodgo.domain.Driver;
import vn.edu.sgu.foodgo.exception.NoDriverAvailableException;
import vn.edu.sgu.foodgo.repo.DriverRepository;
import vn.edu.sgu.foodgo.repo.EventPublisher;
import vn.edu.sgu.foodgo.service.DriverAssignmentService;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * CÂU 5 – TDD + Mock: DriverAssignmentService.assign (2đ)
 * Yêu cầu đề bài:
 * - Phát triển hàm assign(orderId) theo TDD (mỗi bước một cặp commit red -> green) với mọi phụ thuộc là mock.
 * - Đặc tả:
 *   R1: Gọi findAvailableNear(orderId) (có thể trả danh sách chưa sắp xếp). Bỏ qua tài xế cách > 5 km.
 *   R2: Thử giữ tài xế gần nhất trước bằng tryReserve(driverId, orderId). Nếu true -> publish "DRIVER_ASSIGNED" và trả driverId.
 *   R3: Nếu tryReserve trả false -> thử tiếp tài xế gần kế tiếp.
 *   R4: Tối đa 3 lần thử. Danh sách rỗng, hết tài xế hợp lệ, hoặc thất bại cả 3 lần -> publish "ORDER_WAITING"
 *       rồi ném NoDriverAvailableException.
 *   R5: Không bao giờ publish "DRIVER_ASSIGNED" khi thất bại và không publish cả 2 sự kiện trong 1 lần gọi.
 */
@ExtendWith(MockitoExtension.class)
class DriverAssignmentServiceTest {

    @Mock // Giả lập repository tìm tài xế và giữ chỗ tài xế
    private DriverRepository driverRepository;

    @Mock // Giả lập kênh phát sự kiện hệ thống
    private EventPublisher eventPublisher;

    private DriverAssignmentService service;

    @BeforeEach
    void setUp() {
        service = new DriverAssignmentService(driverRepository, eventPublisher);
    }

    // C5-01 (R2): Trường hợp cơ bản – có 1 tài xế 2 km, tryReserve trả true -> trả về "D1" và publish "DRIVER_ASSIGNED".
    @Test
    @DisplayName("C5-01: Một tài xế 2 km, tryReserve trả true -> trả về id đó và publish DRIVER_ASSIGNED")
    void shouldAssignSingleAvailableDriver() {
        when(driverRepository.findAvailableNear("ORD-1"))
            .thenReturn(List.of(new Driver("D1", 2.0)));
        when(driverRepository.tryReserve("D1", "ORD-1"))
            .thenReturn(true);

        String assigned = service.assign("ORD-1");

        assertThat(assigned).isEqualTo("D1");
        verify(eventPublisher).publish("DRIVER_ASSIGNED", "ORD-1");
    }

    // C5-02 (R1 - sắp xếp): Repository trả danh sách chưa sắp xếp (4.5 / 1.2 / 3.0 km).
    // Dùng InOrder chứng minh tài xế gần nhất (1.2 km) được tryReserve trước, các tài xế xa hơn không bị gọi.
    @Test
    @DisplayName("C5-02: Ba tài xế 4.5 / 1.2 / 3.0 km (chưa sắp xếp) -> tài xế 1.2 km được thử trước (InOrder)")
    void shouldTryNearestDriverFirstWhenRepositoryReturnsUnsorted() {
        when(driverRepository.findAvailableNear("ORD-1")).thenReturn(List.of(
            new Driver("D-4.5", 4.5),
            new Driver("D-1.2", 1.2),
            new Driver("D-3.0", 3.0)
        ));
        when(driverRepository.tryReserve("D-1.2", "ORD-1")).thenReturn(true);

        String assigned = service.assign("ORD-1");

        assertThat(assigned).isEqualTo("D-1.2");
        InOrder inOrder = inOrder(driverRepository, eventPublisher);
        inOrder.verify(driverRepository).findAvailableNear("ORD-1");
        inOrder.verify(driverRepository).tryReserve("D-1.2", "ORD-1");
        inOrder.verify(eventPublisher).publish("DRIVER_ASSIGNED", "ORD-1");
        verify(driverRepository, never()).tryReserve("D-4.5", "ORD-1");
        verify(driverRepository, never()).tryReserve("D-3.0", "ORD-1");
    }

    // C5-03 (R3 - thử tiếp khi bận): Tài xế gần nhất D1 trả false -> thử tiếp D2 trả true -> trả về "D2".
    @Test
    @DisplayName("C5-03: Tài xế gần nhất trả false, tài xế thứ hai trả true -> trả về tài xế thứ hai")
    void shouldFallbackToNextDriverWhenNearestTryReserveReturnsFalse() {
        when(driverRepository.findAvailableNear("ORD-1")).thenReturn(List.of(
            new Driver("D1", 1.0),
            new Driver("D2", 2.5)
        ));
        when(driverRepository.tryReserve("D1", "ORD-1")).thenReturn(false);
        when(driverRepository.tryReserve("D2", "ORD-1")).thenReturn(true);

        String assigned = service.assign("ORD-1");

        assertThat(assigned).isEqualTo("D2");
        InOrder inOrder = inOrder(driverRepository, eventPublisher);
        inOrder.verify(driverRepository).tryReserve("D1", "ORD-1");
        inOrder.verify(driverRepository).tryReserve("D2", "ORD-1");
        inOrder.verify(eventPublisher).publish("DRIVER_ASSIGNED", "ORD-1");
    }

    // C5-04 (R4 - giới hạn tối đa 3 lần thử): Có 5 tài xế đều trả false.
    // Kiểm tra tryReserve chỉ được gọi đúng times(3), sau đó publish "ORDER_WAITING" (không publish "DRIVER_ASSIGNED")
    // và ném NoDriverAvailableException.
    @Test
    @DisplayName("C5-04: Năm tài xế đều trả false -> tryReserve đúng 3 lần, publish ORDER_WAITING, ném NoDriverAvailableException")
    void shouldLimitToThreeAttemptsAndPublishOrderWaitingWhenAllFail() {
        when(driverRepository.findAvailableNear("ORD-1")).thenReturn(List.of(
            new Driver("D1", 1.0),
            new Driver("D2", 2.0),
            new Driver("D3", 3.0),
            new Driver("D4", 4.0),
            new Driver("D5", 4.5)
        ));
        when(driverRepository.tryReserve(anyString(), eq("ORD-1"))).thenReturn(false);

        assertThatThrownBy(() -> service.assign("ORD-1"))
            .isInstanceOf(NoDriverAvailableException.class);

        verify(driverRepository, times(3)).tryReserve(anyString(), eq("ORD-1"));
        verify(eventPublisher).publish("ORDER_WAITING", "ORD-1");
        verify(eventPublisher, never()).publish("DRIVER_ASSIGNED", "ORD-1");
    }

    // C5-05 (R1 - lọc > 5 km): Chỉ có tài xế cách 6.0 km -> bị loại ngay từ bước lọc,
    // không gọi tryReserve lần nào (never()), publish "ORDER_WAITING" và ném NoDriverAvailableException.
    @Test
    @DisplayName("C5-05: Chỉ có tài xế 6 km -> không gọi tryReserve, publish ORDER_WAITING và ném NoDriverAvailableException")
    void shouldSkipDriversBeyondFiveKm() {
        when(driverRepository.findAvailableNear("ORD-1")).thenReturn(List.of(
            new Driver("D-FAR", 6.0)
        ));

        assertThatThrownBy(() -> service.assign("ORD-1"))
            .isInstanceOf(NoDriverAvailableException.class);

        verify(driverRepository, never()).tryReserve(anyString(), anyString());
        verify(eventPublisher).publish("ORDER_WAITING", "ORD-1");
    }

    // C5-06 (R5 - mỗi lần gọi chỉ phát đúng 1 sự kiện):
    // Dùng ArgumentCaptor<String> bắt tham số loại sự kiện truyền vào eventPublisher.publish(...).
    // Kiểm tra cả nhánh thành công (biên đúng 5.0 km vẫn hợp lệ -> đúng 1 sự kiện "DRIVER_ASSIGNED")
    // lẫn nhánh thất bại khi repo trả null -> đúng 1 sự kiện "ORDER_WAITING" và ném NoDriverAvailableException.
    @Test
    @DisplayName("C5-06: Dùng ArgumentCaptor<String> xác nhận chỉ đúng 1 sự kiện được phát ở mỗi trường hợp")
    void shouldPublishExactlyOneEventInBothSuccessAndFailureCases() {
        when(driverRepository.findAvailableNear("ORD-OK"))
            .thenReturn(List.of(new Driver("D-EDGE", 5.0)));
        when(driverRepository.tryReserve("D-EDGE", "ORD-OK")).thenReturn(true);

        String assigned = service.assign("ORD-OK");
        assertThat(assigned).isEqualTo("D-EDGE");

        ArgumentCaptor<String> successEventCaptor = ArgumentCaptor.forClass(String.class);
        verify(eventPublisher, times(1)).publish(successEventCaptor.capture(), eq("ORD-OK"));
        assertThat(successEventCaptor.getAllValues()).containsExactly("DRIVER_ASSIGNED");

        when(driverRepository.findAvailableNear("ORD-EMPTY")).thenReturn(null);
        assertThatThrownBy(() -> service.assign("ORD-EMPTY"))
            .isInstanceOf(NoDriverAvailableException.class);

        ArgumentCaptor<String> failEventCaptor = ArgumentCaptor.forClass(String.class);
        verify(eventPublisher, times(1)).publish(failEventCaptor.capture(), eq("ORD-EMPTY"));
        assertThat(failEventCaptor.getAllValues()).containsExactly("ORDER_WAITING");
    }
}
