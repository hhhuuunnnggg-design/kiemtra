package vn.edu.sgu.foodgo.service;

import vn.edu.sgu.foodgo.repo.DriverRepository;
import vn.edu.sgu.foodgo.repo.EventPublisher;

/** Câu 5 – phát triển theo TDD + mock. Xem đặc tả R1–R5 trong đề. */
public class DriverAssignmentService {
    private final DriverRepository driverRepository;
    private final EventPublisher eventPublisher;

    public DriverAssignmentService(DriverRepository driverRepository, EventPublisher eventPublisher) {
        this.driverRepository = driverRepository;
        this.eventPublisher = eventPublisher;
    }

    public String assign(String orderId) {
        throw new UnsupportedOperationException("Chưa cài đặt");
    }
}
