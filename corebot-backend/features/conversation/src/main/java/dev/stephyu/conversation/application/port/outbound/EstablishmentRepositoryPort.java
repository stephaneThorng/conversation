package dev.stephyu.conversation.application.port.outbound;

import java.math.BigDecimal;
import java.util.Optional;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public interface EstablishmentRepositoryPort {

    Optional<PrincipalInfoSnapshot> findPrincipalInfo(String establishmentId, String language);

    @NullMarked
    record PrincipalInfoSnapshot(
            String establishmentId,
            String code,
            String name,
            String defaultLocale,
            String description,
            String facts,
            LocationSnapshot location,
            boolean reservable) {
    }

    @NullMarked
    record LocationSnapshot(
            String addressLine1,
            @Nullable String addressLine2,
            @Nullable String postalCode,
            String city,
            String countryCode,
            @Nullable BigDecimal latitude,
            @Nullable BigDecimal longitude) {
    }
}
