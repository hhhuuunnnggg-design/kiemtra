package vn.edu.sgu.foodgo.repo;
import vn.edu.sgu.foodgo.domain.Dish;
import java.util.Optional;
public interface MenuRepository { Optional<Dish> findById(String id); }
