package vn.edu.sgu.foodgo.repo;
import vn.edu.sgu.foodgo.domain.Order;
import java.util.Optional;
public interface OrderRepository { Order save(Order o); Optional<Order> findById(String id); }
