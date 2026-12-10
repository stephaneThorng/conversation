package dev.stephyu.conversation.application;

import dev.stephyu.conversation.application.port.outbound.ReservationRepositoryPort;
import dev.stephyu.conversation.application.port.outbound.TransactionPort;
import dev.stephyu.conversation.application.usecase.ReservationUseCase;
import dev.stephyu.conversation.domain.reservation.CapacityDecision;
import dev.stephyu.conversation.domain.reservation.CapacitySnapshot;
import dev.stephyu.conversation.domain.reservation.NewReservation;
import dev.stephyu.conversation.domain.reservation.ReservationPolicy;
import dev.stephyu.conversation.domain.reservation.ReservationReference;
import dev.stephyu.conversation.domain.reservation.ReservationSummary;
import java.util.Objects;
import java.util.Optional;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class ReservationService implements ReservationUseCase {

    private static final int MAX_REFERENCE_ATTEMPTS = 20;

    private final ReservationRepositoryPort repository;
    private final TransactionPort transactions;
    private final ReservationPolicy policy;

    public ReservationService(ReservationRepositoryPort repository, TransactionPort transactions, ReservationPolicy policy) {
        this.repository = Objects.requireNonNull(repository, "repository must not be null");
        this.transactions = Objects.requireNonNull(transactions, "transactions must not be null");
        this.policy = Objects.requireNonNull(policy, "policy must not be null");
    }

    @Override
    public CreateReservationResult createReservation(CreateReservationCommand command) {
        Objects.requireNonNull(command, "command must not be null");
        return transactions.inTransaction(() -> {
            // Locks before reading the existing reservations, so a concurrent booking is either
            // visible here or waits for this transaction to end.
            CapacitySnapshot snapshot = repository.loadCapacitySnapshot(command.establishmentId(), command.date(), true);
            return switch (policy.evaluate(command.toRequest(), snapshot)) {
                case CapacityDecision.Rejected rejected -> new CreateReservationResult.Rejected(rejected.reason());
                case CapacityDecision.Accepted accepted -> {
                    ReservationReference reference = newUniqueReference();
                    repository.insert(new NewReservation(
                            command.establishmentId(),
                            reference,
                            command.channelUserId(),
                            command.reservationName(),
                            command.date(),
                            command.time(),
                            accepted.reservationDurationMinutes(),
                            command.peopleCount(),
                            accepted.tables()));
                    yield new CreateReservationResult.Created(reference);
                }
            };
        });
    }

    @Override
    public CapacityDecision checkCapacity(CheckCapacityQuery query) {
        Objects.requireNonNull(query, "query must not be null");
        CapacitySnapshot snapshot = repository.loadCapacitySnapshot(query.establishmentId(), query.date(), false);
        return policy.evaluate(query.toRequest(), snapshot);
    }

    @Override
    public Optional<ReservationSummary> findReservation(ReservationLookup lookup) {
        Objects.requireNonNull(lookup, "lookup must not be null");
        return repository.find(lookup.establishmentId(), lookup.reference(), lookup.channelUserId());
    }

    @Override
    public boolean cancelReservation(ReservationLookup lookup) {
        Objects.requireNonNull(lookup, "lookup must not be null");
        return repository.cancel(lookup.establishmentId(), lookup.reference(), lookup.channelUserId());
    }

    private ReservationReference newUniqueReference() {
        for (int attempt = 0; attempt < MAX_REFERENCE_ATTEMPTS; attempt++) {
            ReservationReference candidate = ReservationReference.generate();
            if (!repository.referenceExists(candidate)) {
                return candidate;
            }
        }
        throw new IllegalStateException("Unable to generate a unique reservation reference");
    }
}
