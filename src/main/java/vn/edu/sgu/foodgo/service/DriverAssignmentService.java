package vn.edu.sgu.foodgo.service;

import vn.edu.sgu.foodgo.domain.Driver;
import vn.edu.sgu.foodgo.exception.NoDriverAvailableException;
import vn.edu.sgu.foodgo.repo.DriverRepository;
import vn.edu.sgu.foodgo.repo.EventPublisher;

import java.util.Comparator;
import java.util.List;

/** Câu 5 – phát triển theo TDD + mock. Xem đặc tả R1–R5 trong đề. */
public class DriverAssignmentService {
    private static final int MAX_ATTEMPTS = 3;
    private static final double MAX_DISTANCE_KM = 5.0;

    private final DriverRepository driverRepository;
    private final EventPublisher eventPublisher;

    public DriverAssignmentService(DriverRepository driverRepository, EventPublisher eventPublisher) {
        this.driverRepository = driverRepository;
        this.eventPublisher = eventPublisher;
    }

    public String assign(String orderId) {
        List<Driver> rawDrivers = driverRepository.findAvailableNear(orderId);
        List<Driver> drivers = (rawDrivers == null ? List.<Driver>of() : rawDrivers).stream()
            .filter(d -> d.distanceKm() <= MAX_DISTANCE_KM)
            .sorted(Comparator.comparingDouble(Driver::distanceKm))
            .limit(MAX_ATTEMPTS)
            .toList();
        for (Driver driver : drivers) {
            if (driverRepository.tryReserve(driver.id(), orderId)) {
                eventPublisher.publish("DRIVER_ASSIGNED", orderId);
                return driver.id();
            }
        }
        eventPublisher.publish("ORDER_WAITING", orderId);
        throw new NoDriverAvailableException("Không tìm thấy tài xế cho đơn " + orderId);
    }
}
