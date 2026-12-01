package vn.edu.sgu.foodgo.repo;
/** Ném PaymentException khi cổng thanh toán lỗi. */
public interface PaymentGateway { void refund(String orderId, long amount); }
