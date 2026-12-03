package vn.edu.sgu.foodgo;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import vn.edu.sgu.foodgo.service.ShippingFeeCalculator;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * CÂU 1 – TDD: ShippingFeeCalculator (2đ)
 * Yêu cầu đề bài:
 * - Tự phát triển hàm calculate(distanceKm, orderTotal) theo TDD (Red -> Green cho từng quy tắc R1..R5).
 * - R1: distanceKm <= 0 hoặc distanceKm > 20 -> ném IllegalArgumentException (kiểm tra trước R2).
 * - R2: orderTotal >= 300.000 đ -> phí = 0 đ (miễn phí) với mọi khoảng cách hợp lệ.
 * - R3: Khoảng cách <= 3 km -> phí 15.000 đ.
 * - R4: Trên 3 km -> 15.000 đ + 5.000 đ cho mỗi km tiếp theo (làm tròn lên theo km, vd 3.01 km -> 4 km -> 20.000 đ).
 * - R5: Phí giao hàng tối đa là 50.000 đ (từ > 10 km trở đi sẽ bị chặn ở 50.000 đ).
 * - Dùng @ParameterizedTest + @CsvSource (>= 8 bộ dữ liệu) phủ đủ các biên: 0; 0.01; 3; 3.01; 10; 10.01; 20; 20.01 km
 *   và biên tổng đơn 299.999 / 300.000 đ.
 */
class ShippingFeeCalculatorTest {

    private final ShippingFeeCalculator calculator = new ShippingFeeCalculator();

    // C1-01: Kiểm thử R1 (biên không hợp lệ).
    // @ParameterizedTest + @CsvSource chạy lặp lại 1 hàm test với nhiều bộ (distanceKm, orderTotal).
    // Kiểm tra biên 0, số âm, biên 20.01 và số > 20; kể cả khi đơn >= 300.000 vẫn phải ném IllegalArgumentException.
    @ParameterizedTest(name = "distanceKm={0}, orderTotal={1} -> IllegalArgumentException")
    @DisplayName("C1-01: R1 - khoảng cách <= 0 hoặc > 20 ném IllegalArgumentException")
    @CsvSource({
        "0, 299999",
        "-0.5, 300000",
        "20.01, 299999",
        "25, 300000"
    })
    void shouldThrowExceptionWhenDistanceOutOfRange(double distanceKm, long orderTotal) {
        // assertThatThrownBy (AssertJ) bắt exception phát sinh trong lambda và kiểm tra đúng kiểu ngoại lệ.
        assertThatThrownBy(() -> calculator.calculate(distanceKm, orderTotal))
            .isInstanceOf(IllegalArgumentException.class);
    }

    // C1-02: Kiểm thử các quy tắc tính phí hợp lệ R2..R5 (11 bộ dữ liệu phủ đủ mọi biên).
    // - 0.01 / 3 / 10.01 / 20 km với đơn 300.000 đ -> 0 đ (R2).
    // - 0.01 và 3 km với đơn 299.999 đ -> 15.000 đ (R3).
    // - 3.01 và 3.1 km -> làm tròn lên 4 km (vượt 1 km) -> 20.000 đ (R4).
    // - 10 km -> 15.000 + 7*5.000 = 50.000 đ (R4).
    // - 10.01 và 20 km -> tính ra 55.000 / 100.000 đ nhưng bị chặn tối đa 50.000 đ (R5).
    @ParameterizedTest(name = "distanceKm={0}, orderTotal={1} -> fee={2}")
    @DisplayName("C1-02: Tính phí giao hàng theo khoảng cách và giá trị đơn hàng (R2-R5)")
    @CsvSource({
        "0.01, 300000, 0",
        "3, 300000, 0",
        "10.01, 300000, 0",
        "20, 300000, 0",
        "0.01, 299999, 15000",
        "3, 299999, 15000",
        "3.01, 299999, 20000",
        "3.1, 200000, 20000",
        "10, 299999, 50000",
        "10.01, 299999, 50000",
        "20, 299999, 50000"
    })
    void shouldCalculateShippingFee(double distanceKm, long orderTotal, long expectedFee) {
        assertThat(calculator.calculate(distanceKm, orderTotal)).isEqualTo(expectedFee);
    }
}
