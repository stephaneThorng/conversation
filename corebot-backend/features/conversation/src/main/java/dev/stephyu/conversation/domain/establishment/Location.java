package dev.stephyu.conversation.domain.establishment;

import java.math.BigDecimal;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public record Location(
        String addressLine1,
        @Nullable String addressLine2,
        @Nullable String postalCode,
        String city,
        String countryCode,
        @Nullable BigDecimal latitude,
        @Nullable BigDecimal longitude) {
}
