package dev.stephyu.conversation.application.port.outbound;

import dev.stephyu.conversation.domain.EstablishmentId;
import dev.stephyu.conversation.domain.reservation.CapacitySnapshot;
import dev.stephyu.conversation.domain.reservation.NewReservation;
import dev.stephyu.conversation.domain.reservation.ReservationReference;
import dev.stephyu.conversation.domain.reservation.ReservationSummary;
import java.time.LocalDate;
import java.util.Optional;
import org.jspecify.annotations.NullMarked;

/** Reservation storage. Holds no business rule: decisions belong to {@code ReservationPolicy}. */
@NullMarked
public interface ReservationRepositoryPort {

    /**
     * Loads what is needed to decide on a reservation for this date.
     *
     * @param lockForBooking when true, serializes concurrent bookings of the establishment until the
     *                       current transaction ends, so the returned reservations cannot go stale before
     *                       {@link #insert}. Must then be called inside {@link TransactionPort#inTransaction}.
     */
    CapacitySnapshot loadCapacitySnapshot(EstablishmentId establishmentId, LocalDate date, boolean lockForBooking);

    boolean referenceExists(ReservationReference reference);

    void insert(NewReservation reservation);

    Optional<ReservationSummary> find(
            EstablishmentId establishmentId, ReservationReference reference, String channelUserId);

    /** Cancels the reservation; returns false when no active reservation matches. */
    boolean cancel(EstablishmentId establishmentId, ReservationReference reference, String channelUserId);
}
