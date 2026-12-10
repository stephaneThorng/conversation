package dev.stephyu.conversation.domain.establishment;

import org.jspecify.annotations.NullMarked;

/** Public information of an establishment, already localized in one language. */
@NullMarked
public record EstablishmentInfo(
        String establishmentId,
        String code,
        String name,
        String defaultLocale,
        String description,
        String facts,
        Location location,
        boolean reservable) {
}
