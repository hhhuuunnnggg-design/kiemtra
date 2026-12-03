# Kết quả kiểm thử FoodGo (`foodgo-exam`)

## 1. Kết quả lần chạy `mvn test` cuối cùng

Lệnh chạy (trên môi trường Maven 3.8.7 / Java 21 với `maven-compiler-plugin:3.1`):

```bash
mvn -Dmaven.compiler.source=17 -Dmaven.compiler.target=17 clean test
```

Kết quả:

```text
[INFO] Tests run: 15, Failures: 0, Errors: 0, Skipped: 0 -- in vn.edu.sgu.foodgo.ShippingFeeCalculatorTest
[INFO] Tests run: 6, Failures: 0, Errors: 0, Skipped: 0 -- in vn.edu.sgu.foodgo.OrderServiceCancelTest
[INFO] Tests run: 5, Failures: 0, Errors: 0, Skipped: 0 -- in vn.edu.sgu.foodgo.OrderServicePlaceOrderTest
[INFO] Tests run: 7, Failures: 0, Errors: 0, Skipped: 0 -- in vn.edu.sgu.foodgo.VoucherServiceTest
[INFO] Tests run: 6, Failures: 0, Errors: 0, Skipped: 0 -- in vn.edu.sgu.foodgo.DriverAssignmentServiceTest
[INFO]
[INFO] Results:
[INFO]
[INFO] Tests run: 39, Failures: 0, Errors: 0, Skipped: 0
[INFO]
[INFO] BUILD SUCCESS
```

Tổng cộng: **39/39 test case PASS** (`Failures: 0, Errors: 0, Skipped: 0`).

---

## 2. Giải thích các test FAIL ở Câu 4 (`OrderService.cancel`) trước khi sửa

Khi chạy `OrderServiceCancelTest` trên mã nguồn ban đầu của `OrderService.cancel` (commit `3ac8bee`), có **2 test FAIL/ERROR** (trên tổng số 6 test):

1. **`C4-02` (`shouldAllowCancelAtExactFiveMinuteBoundary`) – ERROR (`CancelNotAllowedException: Quá thời gian hủy`)**:
   - **Dòng code sai**: `OrderService.java` dòng 46:
     ```java
     if (!clock.instant().isBefore(deadline))
         throw new CancelNotAllowedException("Quá thời gian hủy");
     ```
   - **Nguyên nhân**: Theo đặc tả, đơn được hủy khi `clock.instant() <= createdAt + 5 phút` (đúng mốc 5 phút vẫn hợp lệ). Phép kiểm tra `!clock.instant().isBefore(deadline)` trả về `true` cả khi `clock.instant().equals(deadline)`, làm từ chối sai trường hợp hủy đúng 5 phút.
   - **Cách sửa**: Đổi điều kiện thành:
     ```java
     if (clock.instant().isAfter(deadline))
     ```

2. **`C4-05` (`shouldSaveRefundPendingAndNotifyWhenRefundFails`) – FAILURE (`Wanted but not invoked: orderRepository.save(...)`)**:
   - **Dòng code sai**: `OrderService.java` khối `catch (PaymentException e)` (dòng 53–56):
     ```java
     } catch (PaymentException e) {
         order.setStatus(OrderStatus.REFUND_PENDING);
         notificationService.send(order.getCustomerId(), "Đơn " + orderId + " chờ hoàn tiền");
     }
     ```
   - **Nguyên nhân**: Khi `paymentGateway.refund(...)` ném `PaymentException`, code có đổi trạng thái thành `REFUND_PENDING` và gửi thông báo, nhưng **quên gọi `orderRepository.save(order)`** nên đơn không được lưu trạng thái mới xuống repository.
   - **Cách sửa**: Bổ sung `orderRepository.save(order);` ngay sau `order.setStatus(OrderStatus.REFUND_PENDING);` (trước `notificationService.send(...)`).

Sau khi sửa cả 2 lỗi (commit `84ba335`), toàn bộ 6/6 test trong `OrderServiceCancelTest` đều PASS.
