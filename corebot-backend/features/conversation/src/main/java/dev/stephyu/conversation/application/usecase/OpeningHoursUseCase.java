package dev.stephyu.conversation.application.usecase;

import dev.stephyu.conversation.domain.EstablishmentId;
import dev.stephyu.conversation.domain.availability.AvailabilitySnapshot;
import java.time.LocalDate;
import java.time.LocalTime;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public interface OpeningHoursUseCase {

    /** Weekly schedule and upcoming closures; also tells whether the requested date (and time) is open. */
    AvailabilitySnapshot getOpeningHours(OpeningHoursQuery query);

    @NullMarked
    record OpeningHoursQuery(EstablishmentId establishmentId, @Nullable LocalDate date, @Nullable LocalTime time) {

        public OpeningHoursQuery {
            if (time != null && date == null) {
                throw new IllegalArgumentException("a time can only be checked when a date is provided");
            }
        }
    }
}
