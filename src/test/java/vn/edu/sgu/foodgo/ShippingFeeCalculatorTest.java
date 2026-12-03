package vn.edu.sgu.foodgo;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import vn.edu.sgu.foodgo.service.ShippingFeeCalculator;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ShippingFeeCalculatorTest {

    private final ShippingFeeCalculator calculator = new ShippingFeeCalculator();

    @ParameterizedTest(name = "distanceKm={0}, orderTotal={1} -> IllegalArgumentException")
    @DisplayName("C1-01: R1 - khoảng cách <= 0 hoặc > 20 ném IllegalArgumentException")
    @CsvSource({
        "0, 299999",
        "-0.5, 300000",
        "20.01, 299999",
        "25, 300000"
    })
    void shouldThrowExceptionWhenDistanceOutOfRange(double distanceKm, long orderTotal) {
        assertThatThrownBy(() -> calculator.calculate(distanceKm, orderTotal))
            .isInstanceOf(IllegalArgumentException.class);
    }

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
