package dev.stephyu.conversation.domain.availability;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

/** Whether an establishment is open on a requested date, and optionally at a requested time. */
@NullMarked
public record RequestedAvailability(
        LocalDate date,
        @Nullable LocalTime time,
        boolean openForDate,
        @Nullable Boolean openForTime,
        String status,
        List<OpeningSlot> daySlots,
        @Nullable Closure closure,
        @Nullable String reason) {

    public static final String OPEN = "OPEN";
    public static final String CLOSED = "CLOSED";

    public RequestedAvailability {
        daySlots = List.copyOf(daySlots);
    }

    /**
     * An exceptional closure wins over the weekly schedule. A time is open when it falls inside a slot
     * (opening time included, closing time excluded).
     */
    public static RequestedAvailability evaluate(
            LocalDate date, @Nullable LocalTime time, List<OpeningSlot> daySlots, @Nullable Closure closure) {
        if (closure != null) {
            return new RequestedAvailability(
                    date, time, false, time == null ? null : false, CLOSED, daySlots, closure, "closure");
        }
        if (daySlots.isEmpty()) {
            return new RequestedAvailability(
                    date, time, false, time == null ? null : false, CLOSED, daySlots, null, "no_opening_hours");
        }
        if (time == null) {
            return new RequestedAvailability(date, null, true, null, OPEN, daySlots, null, null);
        }
        boolean openForTime = daySlots.stream()
                .anyMatch(slot -> !time.isBefore(slot.openTime()) && time.isBefore(slot.closeTime()));
        return openForTime
                ? new RequestedAvailability(date, time, true, true, OPEN, daySlots, null, null)
                : new RequestedAvailability(date, time, true, false, CLOSED, daySlots, null, "outside_opening_hours");
    }
}
