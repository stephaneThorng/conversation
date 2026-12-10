package dev.stephyu.conversation.domain.reservation;

import java.time.LocalDate;
import java.time.LocalTime;
import org.jspecify.annotations.NullMarked;

@NullMarked
public record ReservationSummary(
        ReservationReference reference,
        String reservationName,
        LocalDate date,
        LocalTime time,
        int peopleCount) {
}
