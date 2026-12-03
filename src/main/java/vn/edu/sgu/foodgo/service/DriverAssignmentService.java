package vn.edu.sgu.foodgo.service;

import vn.edu.sgu.foodgo.domain.Driver;
import vn.edu.sgu.foodgo.repo.DriverRepository;
import vn.edu.sgu.foodgo.repo.EventPublisher;

import java.util.Comparator;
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
        List<Driver> drivers = driverRepository.findAvailableNear(orderId).stream()
            .sorted(Comparator.comparingDouble(Driver::distanceKm))
            .toList();
        for (Driver driver : drivers) {
            if (driverRepository.tryReserve(driver.id(), orderId)) {
                eventPublisher.publish("DRIVER_ASSIGNED", orderId);
                return driver.id();
            }
        }
        throw new UnsupportedOperationException("Chưa cài đặt");
    }
}
