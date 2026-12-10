package dev.stephyu.conversation.domain.reservation;

import org.jspecify.annotations.NullMarked;

@NullMarked
public record ReservationConfig(int reservationDurationMinutes, boolean allowTableMerging, int maxAdvanceDays) {
}
