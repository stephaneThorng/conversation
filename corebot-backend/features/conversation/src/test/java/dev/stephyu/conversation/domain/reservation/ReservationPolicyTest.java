package dev.stephyu.conversation.domain.reservation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import dev.stephyu.conversation.domain.availability.Closure;
import dev.stephyu.conversation.domain.availability.OpeningSlot;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

final class ReservationPolicyTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 6, 1);
    private static final LocalDate DATE = TODAY.plusDays(2);
    private static final LocalTime DINNER = LocalTime.of(19, 0);
    private static final ReservationConfig MERGING = new ReservationConfig(120, true, 60);
    private static final ReservationConfig NO_MERGING = new ReservationConfig(120, false, 60);
    private static final List<OpeningSlot> DAY_SLOTS = List.of(
            new OpeningSlot(LocalTime.of(12, 0), LocalTime.of(14, 30)),
            new OpeningSlot(LocalTime.of(18, 30), LocalTime.of(23, 0)));

    private static final Table T01 = table("T01", 2);
    private static final Table T02 = table("T02", 4);
    private static final Table T05 = table("T05", 4);
    private static final Table T09 = table("T09", 8);

    private final ReservationPolicy policy =
            new ReservationPolicy(Clock.fixed(Instant.parse("2026-06-01T10:00:00Z"), ZoneOffset.UTC));

    @Test
    void shouldRejectWhenEstablishmentHasNoReservationConfig() {
        CapacityDecision.Rejected rejected = rejected(request(2), CapacitySnapshot.withoutConfig());

        assertEquals(RejectionReason.RESERVATION_CONFIG_MISSING, rejected.reason());
        assertEquals(2, rejected.requestedPeopleCount());
    }

    @Test
    void shouldRejectInvalidPeopleCount() {
        assertEquals(RejectionReason.INVALID_PEOPLE_COUNT, rejected(request(0), snapshot(MERGING, T01)).reason());
    }

    @Test
    void shouldRejectDateInThePast() {
        var request = new ReservationRequest(TODAY.minusDays(1), DINNER, 2);

        assertEquals(RejectionReason.DATE_IN_PAST, rejected(request, snapshot(MERGING, T01)).reason());
    }

    @Test
    void shouldAcceptTodayAndTheLastDayOfTheAdvanceWindow() {
        assertInstanceOf(CapacityDecision.Accepted.class,
                policy.evaluate(new ReservationRequest(TODAY, DINNER, 2), snapshot(MERGING, T01)));
        assertInstanceOf(CapacityDecision.Accepted.class,
                policy.evaluate(new ReservationRequest(TODAY.plusDays(60), DINNER, 2), snapshot(MERGING, T01)));
    }

    @Test
    void shouldRejectBeyondTheAdvanceWindow() {
        var request = new ReservationRequest(TODAY.plusDays(61), DINNER, 2);

        assertEquals(RejectionReason.TOO_FAR_IN_ADVANCE, rejected(request, snapshot(MERGING, T01)).reason());
    }

    @Test
    void shouldRejectExceptionalClosure() {
        var snapshot = new CapacitySnapshot(MERGING, new Closure(DATE, "private event"), DAY_SLOTS, List.of(T01), List.of());

        assertEquals(RejectionReason.CLOSED_EXCEPTION, rejected(request(2), snapshot).reason());
    }

    @Test
    void shouldRejectDayWithoutOpeningHours() {
        var snapshot = new CapacitySnapshot(MERGING, null, List.of(), List.of(T01), List.of());

        assertEquals(RejectionReason.CLOSED_DAY, rejected(request(2), snapshot).reason());
    }

    @Test
    void shouldRejectWhenTheReservationWouldEndAfterClosingAndSuggestTheSlots() {
        var request = new ReservationRequest(DATE, LocalTime.of(13, 0), 2);

        CapacityDecision.Rejected rejected = rejected(request, snapshot(MERGING, T01));

        assertEquals(RejectionReason.OUTSIDE_OPENING_HOURS, rejected.reason());
        assertEquals(List.of("12:00-14:30", "18:30-23:00"), rejected.suggestedAlternatives());
    }

    @Test
    void shouldAllocateTheSmallestTableThatFits() {
        CapacityDecision.Accepted accepted = accepted(request(3), snapshot(MERGING, T09, T02, T01));

        assertEquals(List.of(T02), accepted.tables());
        assertEquals(4, accepted.availableSeats());
        assertEquals(120, accepted.reservationDurationMinutes());
    }

    @Test
    void shouldMergeTheCombinationWithTheFewestSeats() {
        CapacityDecision.Accepted accepted = accepted(request(9), snapshot(MERGING, T01, T05, T09));

        assertEquals(List.of(T01, T09), accepted.tables());
        assertEquals(10, accepted.availableSeats());
    }

    @Test
    void shouldNotMergeMoreThanThreeTables() {
        Table t1 = table("T1", 2);
        Table t2 = table("T2", 2);
        Table t3 = table("T3", 2);
        Table t4 = table("T4", 2);

        CapacityDecision.Rejected rejected = rejected(request(8), snapshot(MERGING, t1, t2, t3, t4));

        assertEquals(RejectionReason.NO_CAPACITY, rejected.reason());
        assertEquals(8, rejected.availableSeats());
    }

    @Test
    void shouldSkipTablesHeldByAnOverlappingReservation() {
        var holdsT01 = new ExistingReservation(T01.tableId(), DATE, LocalTime.of(18, 0), 120, true);
        var snapshot = new CapacitySnapshot(MERGING, null, DAY_SLOTS, List.of(T01, T02), List.of(holdsT01));

        assertEquals(List.of(T02), accepted(request(2), snapshot).tables());
    }

    @Test
    void shouldReuseATableFreedExactlyAtTheRequestedTime() {
        var endsAtSeven = new ExistingReservation(T01.tableId(), DATE, LocalTime.of(17, 0), 120, true);
        var snapshot = new CapacitySnapshot(MERGING, null, DAY_SLOTS, List.of(T01, T02), List.of(endsAtSeven));

        assertEquals(List.of(T01), accepted(request(2), snapshot).tables());
    }

    @Test
    void shouldIgnoreInactiveTables() {
        Table inactive = new Table(UUID.randomUUID(), "T00", 2, false);

        assertEquals(List.of(T01), accepted(request(2), snapshot(MERGING, inactive, T01)).tables());
    }

    @Test
    void shouldReportNeedsMergingWhenOnlyAMergeWouldFitAndMergingIsDisabled() {
        CapacityDecision.Rejected rejected = rejected(request(5), snapshot(NO_MERGING, T01, T02));

        assertEquals(RejectionReason.NEEDS_MERGING, rejected.reason());
        assertEquals(6, rejected.availableSeats());
        assertEquals(2, rejected.suggestedAlternatives().size());
    }

    @Test
    void shouldReportNoCapacityWhenSeatsAreInsufficient() {
        CapacityDecision.Rejected rejected = rejected(request(30), snapshot(MERGING, T01, T02));

        assertEquals(RejectionReason.NO_CAPACITY, rejected.reason());
        assertEquals(6, rejected.availableSeats());
    }

    private CapacityDecision.Accepted accepted(ReservationRequest request, CapacitySnapshot snapshot) {
        return assertInstanceOf(CapacityDecision.Accepted.class, policy.evaluate(request, snapshot));
    }

    private CapacityDecision.Rejected rejected(ReservationRequest request, CapacitySnapshot snapshot) {
        return assertInstanceOf(CapacityDecision.Rejected.class, policy.evaluate(request, snapshot));
    }

    private static ReservationRequest request(int peopleCount) {
        return new ReservationRequest(DATE, DINNER, peopleCount);
    }

    private static CapacitySnapshot snapshot(ReservationConfig config, Table... tables) {
        return new CapacitySnapshot(config, null, DAY_SLOTS, List.of(tables), List.of());
    }

    private static Table table(String number, int seats) {
        return new Table(UUID.nameUUIDFromBytes(number.getBytes(java.nio.charset.StandardCharsets.UTF_8)), number, seats, true);
    }
}
