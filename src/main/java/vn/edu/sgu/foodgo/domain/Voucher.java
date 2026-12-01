package vn.edu.sgu.foodgo.domain;
import java.time.Instant;
public record Voucher(String code, int percent, long maxDiscount, long minOrder, Instant expiresAt, boolean used) {}
