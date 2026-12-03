package vn.edu.sgu.foodgo.service;

import vn.edu.sgu.foodgo.domain.Driver;
import vn.edu.sgu.foodgo.repo.DriverRepository;
import vn.edu.sgu.foodgo.repo.EventPublisher;

import java.util.List;

/** Câu 5 – phát triển theo TDD + mock. Xem đặc tả R1–R5 trong đề. */
public class DriverAssignmentService {
    private final DriverRepository driverRepository;
    private final EventPublisher eventPublisher;

    public DriverAssignmentService(DriverRepository driverRepository, EventPublisher eventPublisher) {
        this.driverRepository = driverRepository;
        this.eventPublisher = eventPublisher;
    }

    public String assign(String orderId) {
        List<Driver> drivers = driverRepository.findAvailableNear(orderId);
        Driver first = drivers.get(0);
        if (driverRepository.tryReserve(first.id(), orderId)) {
            eventPublisher.publish("DRIVER_ASSIGNED", orderId);
            return first.id();
        }
        throw new UnsupportedOperationException("Chưa cài đặt");
    }
}
