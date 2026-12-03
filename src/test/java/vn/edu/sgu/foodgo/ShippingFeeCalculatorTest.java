package vn.edu.sgu.foodgo;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import vn.edu.sgu.foodgo.service.ShippingFeeCalculator;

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
}
