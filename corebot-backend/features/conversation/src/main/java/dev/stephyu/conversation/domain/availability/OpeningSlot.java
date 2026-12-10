package dev.stephyu.conversation.domain.availability;

import java.time.LocalTime;
import java.util.Objects;
import org.jspecify.annotations.NullMarked;

@NullMarked
public record OpeningSlot(LocalTime openTime, LocalTime closeTime) {

    public OpeningSlot {
        Objects.requireNonNull(openTime, "openTime must not be null");
        Objects.requireNonNull(closeTime, "closeTime must not be null");
    }
}
