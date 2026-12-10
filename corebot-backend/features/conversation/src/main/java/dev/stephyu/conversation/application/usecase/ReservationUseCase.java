package dev.stephyu.conversation.application.usecase;

import dev.stephyu.conversation.domain.EstablishmentId;
import dev.stephyu.conversation.domain.reservation.CapacityDecision;
import dev.stephyu.conversation.domain.reservation.RejectionReason;
import dev.stephyu.conversation.domain.reservation.ReservationReference;
import dev.stephyu.conversation.domain.reservation.ReservationRequest;
import dev.stephyu.conversation.domain.reservation.ReservationSummary;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Optional;
import org.jspecify.annotations.NullMarked;

@NullMarked
public interface ReservationUseCase {

    /** Checks capacity and stores the reservation atomically: two concurrent calls cannot take the same table. */
    CreateReservationResult createReservation(CreateReservationCommand command);

    CapacityDecision checkCapacity(CheckCapacityQuery query);

    /** Only returns an active reservation owned by {@code lookup.channelUserId()}. */
    Optional<ReservationSummary> findReservation(ReservationLookup lookup);

    /** Cancels the reservation; returns false when no active reservation owned by {@code lookup.channelUserId()} matches. */
    boolean cancelReservation(ReservationLookup lookup);

    @NullMarked
    record CreateReservationCommand(
            EstablishmentId establishmentId,
            String channelUserId,
            String reservationName,
            LocalDate date,
            LocalTime time,
            int peopleCount) {

        public CreateReservationCommand {
            channelUserId = requireText(channelUserId, "channelUserId");
            reservationName = requireText(reservationName, "reservationName");
        }

        public ReservationRequest toRequest() {
            return new ReservationRequest(date, time, peopleCount);
        }
    }

    @NullMarked
    record CheckCapacityQuery(EstablishmentId establishmentId, LocalDate date, LocalTime time, int peopleCount) {

        public ReservationRequest toRequest() {
            return new ReservationRequest(date, time, peopleCount);
        }
    }

    @NullMarked
    record ReservationLookup(EstablishmentId establishmentId, ReservationReference reference, String channelUserId) {

        public ReservationLookup {
            channelUserId = requireText(channelUserId, "channelUserId");
        }
    }

    @NullMarked
    sealed interface CreateReservationResult {

        @NullMarked
        record Created(ReservationReference reference) implements CreateReservationResult {
        }

        @NullMarked
        record Rejected(RejectionReason reason) implements CreateReservationResult {
        }
    }

    private static String requireText(String value, String fieldName) {
        String trimmed = value.trim();
        if (trimmed.isEmpty()) {
            throw new IllegalArgumentException(fieldName + " must not be blank");
        }
        return trimmed;
    }
}
