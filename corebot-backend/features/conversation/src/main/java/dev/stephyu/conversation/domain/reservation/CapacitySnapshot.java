package dev.stephyu.conversation.domain.reservation;

import dev.stephyu.conversation.domain.availability.Closure;
import dev.stephyu.conversation.domain.availability.OpeningSlot;
import java.util.List;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

/**
 * Everything the {@link ReservationPolicy} needs to decide on a reservation for one date.
 * A null config means the establishment does not take reservations.
 */
@NullMarked
public record CapacitySnapshot(
        @Nullable ReservationConfig config,
        @Nullable Closure closure,
        List<OpeningSlot> daySlots,
        List<Table> tables,
        List<ExistingReservation> reservations) {

    public CapacitySnapshot {
        daySlots = List.copyOf(daySlots);
        tables = List.copyOf(tables);
        reservations = List.copyOf(reservations);
    }

    public static CapacitySnapshot withoutConfig() {
        return new CapacitySnapshot(null, null, List.of(), List.of(), List.of());
    }
}
