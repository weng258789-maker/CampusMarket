package cn.campus.market;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public final class Models {
    public record Member(long id, String username, String nickname, String passHash) {}
    public record Profile(long id, String username, String nickname) {}
    public record Credentials(
        @NotBlank @Pattern(regexp="[a-zA-Z0-9_]{3,24}") String username,
        @NotBlank @Size(min=8,max=48) String password,
        @Size(max=20) String nickname) {}
    public record Listing(
        @NotBlank @Size(max=48) String title,
        @NotNull @Pattern(regexp="数码|书籍|生活|运动") String category,
        @NotNull @Pattern(regexp="全新|几乎全新|轻微使用|明显使用") String quality,
        @NotNull @DecimalMin("0.01") @Digits(integer=6,fraction=2) BigDecimal price,
        @NotBlank @Size(max=40) String place,
        @NotBlank @Size(max=500) String detail,
        @Size(max=400000) String photo) {}
    public record Item(long id, long sellerId, String seller, String title, String category,
                String quality, BigDecimal price, String place, String detail,
                String art, boolean hasPhoto, String state, LocalDateTime createdAt, boolean starred) {}
    public record Trade(long id, long itemId, long buyerId, long sellerId,
                 String buyer, String seller, String title, String place, String art, boolean hasPhoto,
                 BigDecimal amount, String status, LocalDateTime createdAt) {}
}

