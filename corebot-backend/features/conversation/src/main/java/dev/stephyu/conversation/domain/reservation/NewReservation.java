package dev.stephyu.conversation.domain.reservation;

import dev.stephyu.conversation.domain.EstablishmentId;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import org.jspecify.annotations.NullMarked;

/** A reservation accepted by the {@link ReservationPolicy}, ready to be stored with its allocated tables. */
@NullMarked
public record NewReservation(
        EstablishmentId establishmentId,
        ReservationReference reference,
        String channelUserId,
        String reservationName,
        LocalDate date,
        LocalTime time,
        int durationMinutes,
        int peopleCount,
        List<Table> tables) {

    public NewReservation {
        tables = List.copyOf(tables);
        if (tables.isEmpty()) {
            throw new IllegalArgumentException("a reservation needs at least one table");
        }
    }
}
