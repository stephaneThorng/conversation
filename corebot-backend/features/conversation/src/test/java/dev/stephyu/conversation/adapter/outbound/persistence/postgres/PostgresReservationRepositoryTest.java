package dev.stephyu.conversation.adapter.outbound.persistence.postgres;

import static dev.stephyu.conversation.jooq.generated.Tables.RESTAURANT_CLOSURE;
import static dev.stephyu.conversation.jooq.generated.Tables.RESTAURANT_RESERVATION;
import static dev.stephyu.conversation.jooq.generated.Tables.RESTAURANT_RESERVATION_TABLE_MAP;
import static dev.stephyu.conversation.jooq.generated.Tables.RESTAURANT_TABLE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.stephyu.conversation.application.usecase.ReservationUseCase.CheckCapacityQuery;
import dev.stephyu.conversation.application.usecase.ReservationUseCase.CreateReservationResult;
import dev.stephyu.conversation.application.usecase.ReservationUseCase.ReservationLookup;
import dev.stephyu.conversation.domain.reservation.CapacityDecision;
import dev.stephyu.conversation.domain.reservation.CapacitySnapshot;
import dev.stephyu.conversation.domain.reservation.NewReservation;
import dev.stephyu.conversation.domain.reservation.RejectionReason;
import dev.stephyu.conversation.domain.reservation.ReservationReference;
import dev.stephyu.conversation.domain.reservation.ReservationSummary;
import dev.stephyu.conversation.domain.reservation.Table;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;

/** Reservation persistence exercised through {@code ReservationService}, against a real PostgreSQL. */
final class PostgresReservationRepositoryTest extends PostgresReservationRepositoryTestSupport {

    @Test
    void shouldCreateFindAndCancelReservation() {
        ReservationSlot slot = nextReservableSlot();

        ReservationReference reference = created(reservations.createReservation(command(slot.date(), slot.time(), 2)));

        Optional<ReservationSummary> found = reservations.findReservation(lookup(reference, "channel-user-1"));
        assertTrue(found.isPresent());
        assertEquals(slot.date(), found.get().date());
        assertEquals(slot.time(), found.get().time());
        assertTrue(reservations.findReservation(lookup(reference, "other-user")).isEmpty());

        assertTrue(reservations.cancelReservation(lookup(reference, "channel-user-1")));

        String status = dsl.fetchValue(
                dsl.select(RESTAURANT_RESERVATION.STATUS)
                        .from(RESTAURANT_RESERVATION)
                        .where(RESTAURANT_RESERVATION.REFERENCE_NUMBER.eq(reference.value())));
        assertEquals("CANCELLED", status);
        assertTrue(reservations.findReservation(lookup(reference, "channel-user-1")).isEmpty());
        assertFalse(reservations.cancelReservation(lookup(reference, "channel-user-1")));
    }

    @Test
    void shouldAllocateMergedTablesWhenRequired() {
        ReservationSlot slot = nextReservableSlot();

        ReservationReference reference = created(reservations.createReservation(command(slot.date(), slot.time(), 9)));

        assertEquals(List.of("T01", "T09"), allocatedTables(reference));
    }

    @Test
    void shouldReportDirectTableCapacity() {
        ReservationSlot slot = nextReservableSlot();

        CapacityDecision.Accepted accepted = assertInstanceOf(CapacityDecision.Accepted.class,
                reservations.checkCapacity(new CheckCapacityQuery(ESTABLISHMENT_ID, slot.date(), slot.time(), 2)));

        assertEquals(120, accepted.reservationDurationMinutes());
        assertEquals(2, accepted.availableSeats());
        assertTrue(accepted.canMergeTables());
        assertEquals(List.of("T01"), tableNumbers(accepted.tables()));
    }

    @Test
    void shouldReportMergedTableCapacity() {
        ReservationSlot slot = nextReservableSlot();

        CapacityDecision.Accepted accepted = assertInstanceOf(CapacityDecision.Accepted.class,
                reservations.checkCapacity(new CheckCapacityQuery(ESTABLISHMENT_ID, slot.date(), slot.time(), 9)));

        assertEquals(10, accepted.availableSeats());
        assertEquals(List.of("T01", "T09"), tableNumbers(accepted.tables()));
    }

    @Test
    void shouldReportNoCapacityWhenTablesAreAlreadyOccupied() {
        ReservationSlot slot = nextReservableSlot();
        occupyAllTables(slot.date(), slot.time());

        CapacityDecision.Rejected rejected = assertInstanceOf(CapacityDecision.Rejected.class,
                reservations.checkCapacity(new CheckCapacityQuery(ESTABLISHMENT_ID, slot.date(), slot.time(), 2)));

        assertEquals(RejectionReason.NO_CAPACITY, rejected.reason());
        assertEquals(0, rejected.availableSeats());
    }

    @Test
    void shouldRejectReservationsOnClosedDay() {
        LocalDate monday = nextDateFor(DayOfWeek.MONDAY);

        assertEquals(RejectionReason.CLOSED_DAY,
                rejection(reservations.createReservation(command(monday, LocalTime.of(19, 0), 2))));
    }

    @Test
    void shouldRejectReservationsForTemporaryClosure() {
        LocalDate wednesday = nextDateFor(DayOfWeek.WEDNESDAY);
        createTemporaryClosure(wednesday);

        assertEquals(RejectionReason.CLOSED_EXCEPTION,
                rejection(reservations.createReservation(command(wednesday, LocalTime.of(19, 0), 2))));
    }

    @Test
    void shouldRejectReservationsBeyondAdvanceWindow() {
        LocalDate date = LocalDate.now(ZoneId.systemDefault()).plusDays(61);

        assertEquals(RejectionReason.TOO_FAR_IN_ADVANCE,
                rejection(reservations.createReservation(command(date, LocalTime.of(19, 0), 2))));
    }

    @Test
    void shouldRejectReservationsWhenCapacityIsInsufficient() {
        ReservationSlot slot = nextReservableSlot();

        assertEquals(RejectionReason.NO_CAPACITY,
                rejection(reservations.createReservation(command(slot.date(), slot.time(), 30))));
    }

    /**
     * Without the lock, the second booking reads the reservations before the first one commits, sees every
     * table free and is accepted: a double booking. With it, the second booking waits, then sees the first.
     */
    @Test
    void shouldMakeAConcurrentBookingWaitForTheLockAndThenSeeTheFirstBooking() throws Exception {
        ReservationSlot slot = nextReservableSlot();
        CountDownLatch lockHeld = new CountDownLatch(1);
        CountDownLatch releaseLock = new CountDownLatch(1);

        try (ExecutorService executor = Executors.newFixedThreadPool(2)) {
            Future<?> firstBooking = executor.submit(() -> transactions.inTransaction(() -> {
                CapacitySnapshot snapshot = repository.loadCapacitySnapshot(ESTABLISHMENT_ID, slot.date(), true);
                lockHeld.countDown();
                await(releaseLock);
                repository.insert(new NewReservation(
                        ESTABLISHMENT_ID,
                        ReservationReference.of("LOCKTEST"),
                        "first-user",
                        "First",
                        slot.date(),
                        slot.time(),
                        120,
                        2,
                        snapshot.tables()));
                return null;
            }));
            assertTrue(lockHeld.await(10, TimeUnit.SECONDS));

            Future<CreateReservationResult> secondBooking =
                    executor.submit(() -> reservations.createReservation(command(slot.date(), slot.time(), 2)));
            Thread.sleep(500);
            assertFalse(secondBooking.isDone(), "the second booking must wait for the first one's lock");

            releaseLock.countDown();
            firstBooking.get(10, TimeUnit.SECONDS);
            assertEquals(RejectionReason.NO_CAPACITY, rejection(secondBooking.get(10, TimeUnit.SECONDS)));
        }
    }

    private static void await(CountDownLatch latch) {
        try {
            if (!latch.await(10, TimeUnit.SECONDS)) {
                throw new IllegalStateException("timed out waiting for the test to release the lock");
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(exception);
        }
    }

    private static ReservationReference created(CreateReservationResult result) {
        return assertInstanceOf(CreateReservationResult.Created.class, result).reference();
    }

    private static RejectionReason rejection(CreateReservationResult result) {
        return assertInstanceOf(CreateReservationResult.Rejected.class, result).reason();
    }

    private static ReservationLookup lookup(ReservationReference reference, String channelUserId) {
        return new ReservationLookup(ESTABLISHMENT_ID, reference, channelUserId);
    }

    private static List<String> tableNumbers(List<Table> tables) {
        return tables.stream().map(Table::tableNumber).toList();
    }

    private List<String> allocatedTables(ReservationReference reference) {
        return dsl.select(RESTAURANT_TABLE.TABLE_NUMBER)
                .from(RESTAURANT_RESERVATION_TABLE_MAP)
                .join(RESTAURANT_TABLE)
                .on(RESTAURANT_TABLE.ID.eq(RESTAURANT_RESERVATION_TABLE_MAP.TABLE_ID))
                .join(RESTAURANT_RESERVATION)
                .on(RESTAURANT_RESERVATION.ID.eq(RESTAURANT_RESERVATION_TABLE_MAP.RESERVATION_ID))
                .where(RESTAURANT_RESERVATION.REFERENCE_NUMBER.eq(reference.value()))
                .orderBy(RESTAURANT_TABLE.TABLE_NUMBER.asc())
                .fetch(record -> record.get(RESTAURANT_TABLE.TABLE_NUMBER));
    }

    private ReservationSlot nextReservableSlot() {
        for (int offset = 0; offset < 21; offset++) {
            LocalDate date = LocalDate.now(ZoneId.systemDefault()).plusDays(offset);
            if (isTemporarilyClosed(date)) {
                continue;
            }
            DayOfWeek dayOfWeek = date.getDayOfWeek();
            if (dayOfWeek == DayOfWeek.TUESDAY || dayOfWeek == DayOfWeek.WEDNESDAY || dayOfWeek == DayOfWeek.THURSDAY) {
                return new ReservationSlot(date, LocalTime.of(19, 0));
            }
            if (dayOfWeek == DayOfWeek.FRIDAY || dayOfWeek == DayOfWeek.SATURDAY) {
                return new ReservationSlot(date, LocalTime.of(12, 0));
            }
            if (dayOfWeek == DayOfWeek.SUNDAY) {
                return new ReservationSlot(date, LocalTime.of(11, 30));
            }
        }
        throw new IllegalStateException("Unable to find a reservable slot");
    }

    private boolean isTemporarilyClosed(LocalDate date) {
        return dsl.fetchExists(
                RESTAURANT_CLOSURE,
                RESTAURANT_CLOSURE.ESTABLISHMENT_ID.eq(ESTABLISHMENT_UUID)
                        .and(RESTAURANT_CLOSURE.CLOSURE_DATE.eq(date))
                        .and(RESTAURANT_CLOSURE.ACTIVE.isTrue()));
    }

    private void occupyAllTables(LocalDate date, LocalTime time) {
        int index = 0;
        List<UUID> tableIds = dsl.select(RESTAURANT_TABLE.ID)
                .from(RESTAURANT_TABLE)
                .where(RESTAURANT_TABLE.ESTABLISHMENT_ID.eq(ESTABLISHMENT_UUID))
                .and(RESTAURANT_TABLE.ACTIVE.isTrue())
                .orderBy(RESTAURANT_TABLE.TABLE_NUMBER.asc())
                .fetch(record -> record.get(RESTAURANT_TABLE.ID));

        for (UUID tableId : tableIds) {
            index++;
            UUID reservationId = UUID.fromString(String.format("d2000000-0000-0000-0000-%012d", index));
            dsl.insertInto(RESTAURANT_RESERVATION)
                    .set(RESTAURANT_RESERVATION.ID, reservationId)
                    .set(RESTAURANT_RESERVATION.ESTABLISHMENT_ID, ESTABLISHMENT_UUID)
                    .set(RESTAURANT_RESERVATION.REFERENCE_NUMBER, String.format("OCC%05d", index))
                    .set(RESTAURANT_RESERVATION.CHANNEL_USER_ID, "occupier-" + index)
                    .set(RESTAURANT_RESERVATION.RESERVATION_NAME, "Occupied " + index)
                    .set(RESTAURANT_RESERVATION.DATE, date)
                    .set(RESTAURANT_RESERVATION.TIME, time)
                    .set(RESTAURANT_RESERVATION.DURATION_MINUTES, 120)
                    .set(RESTAURANT_RESERVATION.PEOPLE_COUNT, 2)
                    .set(RESTAURANT_RESERVATION.STATUS, "CONFIRMED")
                    .execute();

            dsl.insertInto(RESTAURANT_RESERVATION_TABLE_MAP)
                    .set(RESTAURANT_RESERVATION_TABLE_MAP.RESERVATION_ID, reservationId)
                    .set(RESTAURANT_RESERVATION_TABLE_MAP.TABLE_ID, tableId)
                    .execute();
        }
    }

    private record ReservationSlot(LocalDate date, LocalTime time) {
    }
}
