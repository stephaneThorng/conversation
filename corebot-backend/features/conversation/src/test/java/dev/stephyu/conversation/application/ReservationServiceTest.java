package dev.stephyu.conversation.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.stephyu.conversation.application.port.outbound.ReservationRepositoryPort;
import dev.stephyu.conversation.application.port.outbound.TransactionPort;
import dev.stephyu.conversation.application.usecase.ReservationUseCase.CheckCapacityQuery;
import dev.stephyu.conversation.application.usecase.ReservationUseCase.CreateReservationCommand;
import dev.stephyu.conversation.application.usecase.ReservationUseCase.CreateReservationResult;
import dev.stephyu.conversation.application.usecase.ReservationUseCase.ReservationLookup;
import dev.stephyu.conversation.domain.EstablishmentId;
import dev.stephyu.conversation.domain.availability.OpeningSlot;
import dev.stephyu.conversation.domain.reservation.CapacityDecision;
import dev.stephyu.conversation.domain.reservation.CapacitySnapshot;
import dev.stephyu.conversation.domain.reservation.NewReservation;
import dev.stephyu.conversation.domain.reservation.RejectionReason;
import dev.stephyu.conversation.domain.reservation.ReservationConfig;
import dev.stephyu.conversation.domain.reservation.ReservationPolicy;
import dev.stephyu.conversation.domain.reservation.ReservationReference;
import dev.stephyu.conversation.domain.reservation.ReservationSummary;
import dev.stephyu.conversation.domain.reservation.Table;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;

final class ReservationServiceTest {

    private static final EstablishmentId ESTABLISHMENT = EstablishmentId.of("7a1e3d5c-9b2f-4e8a-bc10-3f42aee7c201");
    private static final LocalDate DATE = LocalDate.of(2026, 6, 3);
    private static final LocalTime TIME = LocalTime.of(19, 0);
    private static final Table T01 = new Table(UUID.randomUUID(), "T01", 2, true);
    private static final CapacitySnapshot OPEN_WITH_T01 = new CapacitySnapshot(
            new ReservationConfig(120, true, 60),
            null,
            List.of(new OpeningSlot(LocalTime.of(18, 30), LocalTime.of(23, 0))),
            List.of(T01),
            List.of());

    private final FakeTransactions transactions = new FakeTransactions();
    private final FakeRepository repository = new FakeRepository(transactions);
    private final ReservationService service = new ReservationService(
            repository,
            transactions,
            new ReservationPolicy(Clock.fixed(Instant.parse("2026-06-01T10:00:00Z"), ZoneOffset.UTC)));

    @Test
    void shouldLockThenInsertTheAcceptedReservationInOneTransaction() {
        repository.snapshot = OPEN_WITH_T01;

        CreateReservationResult result = service.createReservation(command(2));

        CreateReservationResult.Created created = assertInstanceOf(CreateReservationResult.Created.class, result);
        assertEquals(List.of(true), repository.lockRequests);
        assertTrue(repository.loadedInTransaction);
        assertTrue(repository.insertedInTransaction);
        assertEquals(1, transactions.count);

        NewReservation inserted = repository.inserted.getFirst();
        assertEquals(created.reference(), inserted.reference());
        assertEquals(List.of(T01), inserted.tables());
        assertEquals(120, inserted.durationMinutes());
        assertEquals("Alice", inserted.reservationName());
        assertEquals("channel-user-1", inserted.channelUserId());
    }

    @Test
    void shouldNotInsertARejectedReservation() {
        repository.snapshot = CapacitySnapshot.withoutConfig();

        CreateReservationResult result = service.createReservation(command(2));

        CreateReservationResult.Rejected rejected = assertInstanceOf(CreateReservationResult.Rejected.class, result);
        assertEquals(RejectionReason.RESERVATION_CONFIG_MISSING, rejected.reason());
        assertTrue(repository.inserted.isEmpty());
    }

    @Test
    void shouldDrawAnotherReferenceWhenTheFirstOneIsTaken() {
        repository.snapshot = OPEN_WITH_T01;
        repository.takenReferenceChecks = 1;

        service.createReservation(command(2));

        assertEquals(2, repository.referenceChecks);
        assertEquals(1, repository.inserted.size());
    }

    @Test
    void shouldCheckCapacityWithoutLockingNorTransaction() {
        repository.snapshot = OPEN_WITH_T01;

        CapacityDecision decision = service.checkCapacity(new CheckCapacityQuery(ESTABLISHMENT, DATE, TIME, 2));

        assertInstanceOf(CapacityDecision.Accepted.class, decision);
        assertEquals(List.of(false), repository.lockRequests);
        assertEquals(0, transactions.count);
    }

    @Test
    void shouldReportWhetherACancellationMatchedAReservation() {
        var lookup = new ReservationLookup(ESTABLISHMENT, ReservationReference.of(" a1b2c3d4 "), "channel-user-1");

        repository.cancelResult = false;
        assertFalse(service.cancelReservation(lookup));

        repository.cancelResult = true;
        assertTrue(service.cancelReservation(lookup));
        assertEquals("A1B2C3D4", repository.lastLookupReference);
    }

    private static CreateReservationCommand command(int peopleCount) {
        return new CreateReservationCommand(ESTABLISHMENT, " channel-user-1 ", " Alice ", DATE, TIME, peopleCount);
    }

    private static final class FakeTransactions implements TransactionPort {
        private boolean active;
        private int count;

        @Override
        public <T> T inTransaction(Supplier<T> work) {
            count++;
            active = true;
            try {
                return work.get();
            } finally {
                active = false;
            }
        }
    }

    private static final class FakeRepository implements ReservationRepositoryPort {
        private final FakeTransactions transactions;
        private CapacitySnapshot snapshot = CapacitySnapshot.withoutConfig();
        private final List<Boolean> lockRequests = new ArrayList<>();
        private final List<NewReservation> inserted = new ArrayList<>();
        private boolean loadedInTransaction;
        private boolean insertedInTransaction;
        private int takenReferenceChecks;
        private int referenceChecks;
        private boolean cancelResult;
        private @Nullable String lastLookupReference;

        private FakeRepository(FakeTransactions transactions) {
            this.transactions = transactions;
        }

        @Override
        public CapacitySnapshot loadCapacitySnapshot(EstablishmentId establishmentId, LocalDate date, boolean lockForBooking) {
            lockRequests.add(lockForBooking);
            loadedInTransaction = transactions.active;
            return snapshot;
        }

        @Override
        public boolean referenceExists(ReservationReference reference) {
            referenceChecks++;
            return referenceChecks <= takenReferenceChecks;
        }

        @Override
        public void insert(NewReservation reservation) {
            insertedInTransaction = transactions.active;
            inserted.add(reservation);
        }

        @Override
        public Optional<ReservationSummary> find(
                EstablishmentId establishmentId, ReservationReference reference, String channelUserId) {
            return Optional.empty();
        }

        @Override
        public boolean cancel(EstablishmentId establishmentId, ReservationReference reference, String channelUserId) {
            lastLookupReference = reference.value();
            return cancelResult;
        }
    }
}
