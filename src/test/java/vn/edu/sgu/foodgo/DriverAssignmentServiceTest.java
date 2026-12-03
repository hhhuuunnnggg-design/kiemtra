package vn.edu.sgu.foodgo;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import vn.edu.sgu.foodgo.domain.Driver;
import vn.edu.sgu.foodgo.repo.DriverRepository;
import vn.edu.sgu.foodgo.repo.EventPublisher;
import vn.edu.sgu.foodgo.service.DriverAssignmentService;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DriverAssignmentServiceTest {

    @Mock
    private DriverRepository driverRepository;

    @Mock
    private EventPublisher eventPublisher;

    private DriverAssignmentService service;

    @BeforeEach
    void setUp() {
        service = new DriverAssignmentService(driverRepository, eventPublisher);
    }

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
}
