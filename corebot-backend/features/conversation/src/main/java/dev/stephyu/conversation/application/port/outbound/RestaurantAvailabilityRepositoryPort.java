package dev.stephyu.conversation.application.port.outbound;

import dev.stephyu.conversation.domain.EstablishmentId;
import dev.stephyu.conversation.domain.availability.Closure;
import dev.stephyu.conversation.domain.availability.OpeningSlot;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.jspecify.annotations.NullMarked;

@NullMarked
public interface RestaurantAvailabilityRepositoryPort {

    /** Active slots per day, ordered by opening time. Days without slots may be absent. */
    Map<DayOfWeek, List<OpeningSlot>> loadWeeklyOpeningHours(EstablishmentId establishmentId);

    /** Active closures on or after {@code from}, ordered by date. */
    List<Closure> loadClosuresFrom(EstablishmentId establishmentId, LocalDate from);

    Optional<Closure> findClosure(EstablishmentId establishmentId, LocalDate date);
}
