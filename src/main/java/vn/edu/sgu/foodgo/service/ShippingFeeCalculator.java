package vn.edu.sgu.foodgo.service;

/** Câu 1 – phát triển theo TDD. Xem đặc tả R1–R5 trong đề. */
public class ShippingFeeCalculator {
    public long calculate(double distanceKm, long orderTotal) {
        // R1: Kiểm tra khoảng cách hợp lệ trước tiên (0 < distanceKm <= 20)
        if (distanceKm <= 0 || distanceKm > 20) {
            throw new IllegalArgumentException("Khoảng cách không hợp lệ: " + distanceKm);
        }
        // R2: Đơn từ 300.000 đ trở lên được miễn phí với mọi khoảng cách hợp lệ
        if (orderTotal >= 300_000) {
            return 0;
        }
        // R3: Từ 3 km trở xuống đồng giá 15.000 đ
        if (distanceKm <= 3) {
            return 15_000;
        }
        // R4 & R5: Trên 3 km cộng 5.000 đ/km (làm tròn lên theo km bằng Math.ceil), tối đa 50.000 đ
        long extraKm = (long) Math.ceil(distanceKm) - 3;
        return Math.min(50_000, 15_000 + extraKm * 5_000);
    }
}
