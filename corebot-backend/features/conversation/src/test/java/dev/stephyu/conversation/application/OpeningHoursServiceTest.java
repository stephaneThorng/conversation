package dev.stephyu.conversation.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import dev.stephyu.conversation.application.port.outbound.RestaurantAvailabilityRepositoryPort;
import dev.stephyu.conversation.application.usecase.OpeningHoursUseCase.OpeningHoursQuery;
import dev.stephyu.conversation.domain.EstablishmentId;
import dev.stephyu.conversation.domain.availability.AvailabilitySnapshot;
import dev.stephyu.conversation.domain.availability.Closure;
import dev.stephyu.conversation.domain.availability.OpeningSlot;
import dev.stephyu.conversation.domain.availability.RequestedAvailability;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;

final class OpeningHoursServiceTest {

    private static final EstablishmentId ESTABLISHMENT = EstablishmentId.of("7a1e3d5c-9b2f-4e8a-bc10-3f42aee7c201");
    private static final LocalDate TODAY = LocalDate.of(2026, 6, 1);
    private static final LocalDate WEDNESDAY = LocalDate.of(2026, 6, 3);
    private static final OpeningSlot EVENING = new OpeningSlot(LocalTime.of(18, 30), LocalTime.of(23, 0));

    private final FakeAvailabilityRepository repository = new FakeAvailabilityRepository();
    private final OpeningHoursService service = new OpeningHoursService(
            repository, Clock.fixed(Instant.parse("2026-06-01T10:00:00Z"), ZoneOffset.UTC));

    @Test
    void shouldListTheSevenDaysAndUpcomingClosuresFromToday() {
        AvailabilitySnapshot snapshot = service.getOpeningHours(new OpeningHoursQuery(ESTABLISHMENT, null, null));

        assertEquals(ESTABLISHMENT.value(), snapshot.establishmentId());
        assertEquals(7, snapshot.weeklyOpeningHours().size());
        assertEquals("MONDAY", snapshot.weeklyOpeningHours().getFirst().dayName());
        assertEquals(List.of(), snapshot.weeklyOpeningHours().getFirst().slots());
        assertEquals(List.of(EVENING), snapshot.weeklyOpeningHours().get(2).slots());
        assertEquals(TODAY, repository.closuresFrom);
        assertNull(snapshot.requestedAvailability());
    }

    @Test
    void shouldEvaluateTheRequestedDateAgainstItsDayAndClosure() {
        repository.closure = new Closure(WEDNESDAY, "private event");

        AvailabilitySnapshot snapshot =
                service.getOpeningHours(new OpeningHoursQuery(ESTABLISHMENT, WEDNESDAY, LocalTime.of(19, 0)));

        RequestedAvailability availability = snapshot.requestedAvailability();
        assertNotNull(availability);
        assertEquals("closure", availability.reason());
        assertEquals(List.of(EVENING), availability.daySlots());
    }

    private static final class FakeAvailabilityRepository implements RestaurantAvailabilityRepositoryPort {
        private @Nullable Closure closure;
        private @Nullable LocalDate closuresFrom;

        @Override
        public Map<DayOfWeek, List<OpeningSlot>> loadWeeklyOpeningHours(EstablishmentId establishmentId) {
            return Map.of(DayOfWeek.WEDNESDAY, List.of(EVENING));
        }

        @Override
        public List<Closure> loadClosuresFrom(EstablishmentId establishmentId, LocalDate from) {
            closuresFrom = from;
            return List.of();
        }

        @Override
        public Optional<Closure> findClosure(EstablishmentId establishmentId, LocalDate date) {
            return Optional.ofNullable(closure);
        }
    }
}
