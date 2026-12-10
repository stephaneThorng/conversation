package dev.stephyu.conversation.domain.availability;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import org.junit.jupiter.api.Test;

final class RequestedAvailabilityTest {

    private static final LocalDate DATE = LocalDate.of(2026, 6, 3);
    private static final List<OpeningSlot> SLOTS = List.of(new OpeningSlot(LocalTime.of(18, 30), LocalTime.of(23, 0)));

    @Test
    void shouldBeClosedOnAnExceptionalClosureEvenWithOpeningHours() {
        Closure closure = new Closure(DATE, "private event");

        RequestedAvailability availability = RequestedAvailability.evaluate(DATE, LocalTime.of(19, 0), SLOTS, closure);

        assertEquals(RequestedAvailability.CLOSED, availability.status());
        assertEquals("closure", availability.reason());
        assertFalse(availability.openForDate());
        assertEquals(false, availability.openForTime());
        assertEquals(closure, availability.closure());
    }

    @Test
    void shouldBeClosedOnADayWithoutOpeningHours() {
        RequestedAvailability availability = RequestedAvailability.evaluate(DATE, null, List.of(), null);

        assertEquals(RequestedAvailability.CLOSED, availability.status());
        assertEquals("no_opening_hours", availability.reason());
        assertNull(availability.openForTime());
    }

    @Test
    void shouldBeOpenForTheDateWhenNoTimeIsRequested() {
        RequestedAvailability availability = RequestedAvailability.evaluate(DATE, null, SLOTS, null);

        assertEquals(RequestedAvailability.OPEN, availability.status());
        assertTrue(availability.openForDate());
        assertNull(availability.openForTime());
        assertNull(availability.reason());
    }

    @Test
    void shouldIncludeOpeningTimeAndExcludeClosingTime() {
        assertEquals(true, RequestedAvailability.evaluate(DATE, LocalTime.of(18, 30), SLOTS, null).openForTime());

        RequestedAvailability atClosing = RequestedAvailability.evaluate(DATE, LocalTime.of(23, 0), SLOTS, null);
        assertEquals(RequestedAvailability.CLOSED, atClosing.status());
        assertEquals("outside_opening_hours", atClosing.reason());
        assertTrue(atClosing.openForDate());
        assertEquals(false, atClosing.openForTime());
    }
}
