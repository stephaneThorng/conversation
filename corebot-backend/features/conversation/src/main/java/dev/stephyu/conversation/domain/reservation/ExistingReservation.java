package dev.stephyu.conversation.domain.reservation;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;
import org.jspecify.annotations.NullMarked;

/** A table already held by a reservation, used to detect overlaps. */
@NullMarked
public record ExistingReservation(UUID tableId, LocalDate date, LocalTime time, int durationMinutes, boolean active) {
}
