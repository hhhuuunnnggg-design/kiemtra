package vn.edu.sgu.foodgo.repo;
import vn.edu.sgu.foodgo.domain.Voucher;
import java.util.Optional;
public interface VoucherRepository { Optional<Voucher> findByCode(String code); void markUsed(String code); }
