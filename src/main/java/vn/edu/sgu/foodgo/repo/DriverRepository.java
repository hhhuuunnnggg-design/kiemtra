package vn.edu.sgu.foodgo.repo;
import vn.edu.sgu.foodgo.domain.Driver;
import java.util.List;
public interface DriverRepository { List<Driver> findAvailableNear(String orderId); boolean tryReserve(String driverId, String orderId); }
