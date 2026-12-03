package vn.edu.sgu.foodgo.service;

/** Câu 1 – phát triển theo TDD. Xem đặc tả R1–R5 trong đề. */
public class ShippingFeeCalculator {
    public long calculate(double distanceKm, long orderTotal) {
        if (distanceKm <= 0 || distanceKm > 20) {
            throw new IllegalArgumentException("Khoảng cách không hợp lệ: " + distanceKm);
        }
        if (orderTotal >= 300_000) {
            return 0;
        }
        if (distanceKm <= 3) {
            return 15_000;
        }
        long extraKm = (long) Math.ceil(distanceKm) - 3;
        return Math.min(50_000, 15_000 + extraKm * 5_000);
    }
}
