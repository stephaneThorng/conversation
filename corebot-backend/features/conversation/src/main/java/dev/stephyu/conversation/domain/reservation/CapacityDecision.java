package dev.stephyu.conversation.domain.reservation;

import java.util.List;
import org.jspecify.annotations.NullMarked;

/** Outcome of {@link ReservationPolicy#evaluate}: either the tables to allocate, or why it is refused. */
@NullMarked
public sealed interface CapacityDecision {

    int requestedPeopleCount();

    int reservationDurationMinutes();

    int availableSeats();

    boolean canMergeTables();

    @NullMarked
    record Accepted(
            int requestedPeopleCount,
            int reservationDurationMinutes,
            int availableSeats,
            boolean canMergeTables,
            List<Table> tables) implements CapacityDecision {

        public Accepted {
            tables = List.copyOf(tables);
        }
    }

    @NullMarked
    record Rejected(
            RejectionReason reason,
            int requestedPeopleCount,
            int reservationDurationMinutes,
            int availableSeats,
            boolean canMergeTables,
            List<String> suggestedAlternatives) implements CapacityDecision {

        public Rejected {
            suggestedAlternatives = List.copyOf(suggestedAlternatives);
        }
    }
}
