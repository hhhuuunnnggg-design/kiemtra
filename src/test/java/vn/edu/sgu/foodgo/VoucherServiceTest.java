package vn.edu.sgu.foodgo;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import vn.edu.sgu.foodgo.domain.Voucher;
import vn.edu.sgu.foodgo.exception.VoucherException;
import vn.edu.sgu.foodgo.repo.VoucherRepository;
import vn.edu.sgu.foodgo.service.VoucherService;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * CÂU 3 – Mock test + Clock: VoucherService.apply (2đ)
 * Yêu cầu đề bài:
 * - Kiểm thử hàm apply(code, orderTotal) trả về số tiền được giảm với mã mẫu GIAM20
 *   (giảm 20%, tối đa 30.000 đ, đơn tối thiểu 100.000 đ, hết hạn 2026-12-01T01:00:00Z).
 * - Mỗi test tự tạo VoucherService với Clock.fixed(...) riêng (tách 2 Clock khác nhau cho biên thời gian).
 * - Kiểm tra lý do lỗi của VoucherException bằng extracting("reason") hoặc getReason().
 * - Các nhánh lỗi không được gọi voucherRepository.markUsed(...).
 */
@ExtendWith(MockitoExtension.class)
class VoucherServiceTest {

    private static final Instant EXPIRES_AT = Instant.parse("2026-12-01T01:00:00Z");

    @Mock // Giả lập repository tra cứu và đánh dấu mã giảm giá đã dùng
    private VoucherRepository voucherRepository;

    private Voucher giam20(boolean used) {
        return new Voucher("GIAM20", 20, 30_000, 100_000, EXPIRES_AT, used);
    }

    // C3-01: Đơn đúng mức tối thiểu 100.000 đ -> giảm 20% = 20.000 đ (chưa chạm trần 30.000 đ)
    // và verify rằng voucherRepository.markUsed("GIAM20") đã được gọi.
    @Test
    @DisplayName("C3-01: Đơn 100.000đ -> giảm 20.000đ và markUsed(\"GIAM20\")")
    void shouldApplyDiscountAndMarkUsedForMinimumEligibleOrder() {
        Clock clock = Clock.fixed(EXPIRES_AT, ZoneOffset.UTC);
        VoucherService service = new VoucherService(voucherRepository, clock);
        when(voucherRepository.findByCode("GIAM20")).thenReturn(Optional.of(giam20(false)));

        long discount = service.apply("GIAM20", 100_000);

        assertThat(discount).isEqualTo(20_000L);
        verify(voucherRepository).markUsed("GIAM20");
    }

    // C3-02: Đơn lớn 500.000 đ -> 20% là 100.000 đ nhưng bị chặn ở mức tối đa maxDiscount = 30.000 đ.
    @Test
    @DisplayName("C3-02: Đơn 500.000đ -> giảm bị chặn ở mức tối đa 30.000đ")
    void shouldCapDiscountAtMaxDiscount() {
        Clock clock = Clock.fixed(EXPIRES_AT, ZoneOffset.UTC);
        VoucherService service = new VoucherService(voucherRepository, clock);
        when(voucherRepository.findByCode("GIAM20")).thenReturn(Optional.of(giam20(false)));

        long discount = service.apply("GIAM20", 500_000);

        assertThat(discount).isEqualTo(30_000L);
        verify(voucherRepository).markUsed("GIAM20");
    }

    // C3-03: Biên thời gian hợp lệ – Clock đặt ĐÚNG thời điểm hết hạn (2026-12-01T01:00:00Z).
    // Theo đặc tả, đúng thời điểm expiresAt vẫn còn hiệu lực (isAfter trả false) -> áp dụng thành công.
    @Test
    @DisplayName("C3-03: Clock đặt đúng expiresAt -> voucher vẫn áp dụng được")
    void shouldApplySuccessfullyWhenClockEqualsExpiresAt() {
        Clock exactExpiryClock = Clock.fixed(EXPIRES_AT, ZoneOffset.UTC);
        VoucherService service = new VoucherService(voucherRepository, exactExpiryClock);
        when(voucherRepository.findByCode("GIAM20")).thenReturn(Optional.of(giam20(false)));

        long discount = service.apply("GIAM20", 150_000);

        assertThat(discount).isEqualTo(30_000L);
        verify(voucherRepository).markUsed("GIAM20");
    }

    // C3-04: Biên thời gian hết hạn – Clock đặt SAU expiresAt 1 giây (2026-12-01T01:00:01Z).
    // Ném VoucherException với reason = "EXPIRED" và đảm bảo markUsed không bao giờ được gọi.
    @Test
    @DisplayName("C3-04: Clock đặt expiresAt + 1 giây -> VoucherException lý do EXPIRED, không gọi markUsed")
    void shouldThrowExpiredWhenClockIsOneSecondAfterExpiresAt() {
        Clock expiredClock = Clock.fixed(EXPIRES_AT.plusSeconds(1), ZoneOffset.UTC);
        VoucherService service = new VoucherService(voucherRepository, expiredClock);
        when(voucherRepository.findByCode("GIAM20")).thenReturn(Optional.of(giam20(false)));

        assertThatThrownBy(() -> service.apply("GIAM20", 100_000))
            .isInstanceOf(VoucherException.class)
            .extracting("reason")
            .isEqualTo("EXPIRED");

        verify(voucherRepository, never()).markUsed(anyString());
    }

    // C3-05: Biên giá trị đơn tối thiểu – đơn 99.999 đ (< 100.000 đ) -> reason = "MIN_ORDER", không markUsed.
    @Test
    @DisplayName("C3-05: Đơn 99.999đ -> VoucherException lý do MIN_ORDER, không gọi markUsed")
    void shouldThrowMinOrderWhenOrderTotalBelowMinimum() {
        Clock clock = Clock.fixed(EXPIRES_AT, ZoneOffset.UTC);
        VoucherService service = new VoucherService(voucherRepository, clock);
        when(voucherRepository.findByCode("GIAM20")).thenReturn(Optional.of(giam20(false)));

        assertThatThrownBy(() -> service.apply("GIAM20", 99_999))
            .isInstanceOf(VoucherException.class)
            .extracting("reason")
            .isEqualTo("MIN_ORDER");

        verify(voucherRepository, never()).markUsed(anyString());
    }

    // C3-06: Mã đã được sử dụng trước đó (used = true) -> reason = "USED", không markUsed.
    @Test
    @DisplayName("C3-06: Mã đã dùng (USED) -> VoucherException lý do USED, không gọi markUsed")
    void shouldThrowUsedWhenVoucherAlreadyUsed() {
        Clock clock = Clock.fixed(EXPIRES_AT, ZoneOffset.UTC);
        VoucherService service = new VoucherService(voucherRepository, clock);
        when(voucherRepository.findByCode("GIAM20")).thenReturn(Optional.of(giam20(true)));

        assertThatThrownBy(() -> service.apply("GIAM20", 100_000))
            .isInstanceOf(VoucherException.class)
            .extracting("reason")
            .isEqualTo("USED");

        verify(voucherRepository, never()).markUsed(anyString());
    }

    // C3-07: Mã không tồn tại trong repository (Optional.empty()) -> reason = "NOT_FOUND", không markUsed.
    @Test
    @DisplayName("C3-07: Mã không tồn tại (NOT_FOUND) -> VoucherException lý do NOT_FOUND, không gọi markUsed")
    void shouldThrowNotFoundWhenVoucherDoesNotExist() {
        Clock clock = Clock.fixed(EXPIRES_AT, ZoneOffset.UTC);
        VoucherService service = new VoucherService(voucherRepository, clock);
        when(voucherRepository.findByCode("NO_CODE")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.apply("NO_CODE", 100_000))
            .isInstanceOf(VoucherException.class)
            .extracting("reason")
            .isEqualTo("NOT_FOUND");

        verify(voucherRepository, never()).markUsed(anyString());
    }
}
