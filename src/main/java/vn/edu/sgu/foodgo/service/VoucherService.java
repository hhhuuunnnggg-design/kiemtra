package vn.edu.sgu.foodgo.service;

import vn.edu.sgu.foodgo.domain.Voucher;
import vn.edu.sgu.foodgo.exception.VoucherException;
import vn.edu.sgu.foodgo.repo.VoucherRepository;
import java.time.Clock;

public class VoucherService {
    private final VoucherRepository voucherRepository;
    private final Clock clock;

    public VoucherService(VoucherRepository voucherRepository, Clock clock) {
        this.voucherRepository = voucherRepository;
        this.clock = clock;
    }

    public long apply(String code, long orderTotal) {
        Voucher v = voucherRepository.findByCode(code)
            .orElseThrow(() -> new VoucherException("NOT_FOUND"));
        if (v.used()) throw new VoucherException("USED");
        if (clock.instant().isAfter(v.expiresAt())) throw new VoucherException("EXPIRED");
        if (orderTotal < v.minOrder()) throw new VoucherException("MIN_ORDER");
        long discount = Math.min(orderTotal * v.percent() / 100, v.maxDiscount());
        voucherRepository.markUsed(code);
        return discount;
    }
}
