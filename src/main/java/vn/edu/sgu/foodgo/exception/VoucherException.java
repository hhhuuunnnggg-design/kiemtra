package vn.edu.sgu.foodgo.exception;
public class VoucherException extends RuntimeException {
    private final String reason;
    public VoucherException(String reason) { super(reason); this.reason = reason; }
    public String getReason() { return reason; }
}
