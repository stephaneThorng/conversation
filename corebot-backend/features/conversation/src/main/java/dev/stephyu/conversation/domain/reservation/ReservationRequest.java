package dev.stephyu.conversation.domain.reservation;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Objects;
import org.jspecify.annotations.NullMarked;

@NullMarked
public record ReservationRequest(LocalDate date, LocalTime time, int peopleCount) {

    public ReservationRequest {
        Objects.requireNonNull(date, "date must not be null");
        Objects.requireNonNull(time, "time must not be null");
    }
}
