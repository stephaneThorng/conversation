package dev.stephyu.conversation.domain.availability;

import java.time.LocalDate;
import java.util.Objects;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

/** Exceptional closure of an establishment on a given date. */
@NullMarked
public record Closure(LocalDate closureDate, @Nullable String reason) {

    public Closure {
        Objects.requireNonNull(closureDate, "closureDate must not be null");
    }
}
