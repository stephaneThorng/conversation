package dev.stephyu.conversation.application;

import dev.stephyu.conversation.application.port.outbound.RestaurantAvailabilityRepositoryPort;
import dev.stephyu.conversation.application.usecase.OpeningHoursUseCase;
import dev.stephyu.conversation.domain.EstablishmentId;
import dev.stephyu.conversation.domain.availability.AvailabilitySnapshot;
import dev.stephyu.conversation.domain.availability.Closure;
import dev.stephyu.conversation.domain.availability.OpeningSlot;
import dev.stephyu.conversation.domain.availability.RequestedAvailability;
import dev.stephyu.conversation.domain.availability.WeeklyOpeningHours;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class OpeningHoursService implements OpeningHoursUseCase {

    private final RestaurantAvailabilityRepositoryPort repository;
    private final Clock clock;

    public OpeningHoursService(RestaurantAvailabilityRepositoryPort repository, Clock clock) {
        this.repository = Objects.requireNonNull(repository, "repository must not be null");
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
    }

    @Override
    public AvailabilitySnapshot getOpeningHours(OpeningHoursQuery query) {
        Objects.requireNonNull(query, "query must not be null");
        EstablishmentId establishmentId = query.establishmentId();
        Map<DayOfWeek, List<OpeningSlot>> openingHours = repository.loadWeeklyOpeningHours(establishmentId);

        List<WeeklyOpeningHours> weeklyOpeningHours = Arrays.stream(DayOfWeek.values())
                .map(day -> new WeeklyOpeningHours(day.getValue(), day.name(), openingHours.getOrDefault(day, List.of())))
                .toList();
        List<Closure> upcomingClosures = repository.loadClosuresFrom(establishmentId, LocalDate.now(clock));

        LocalDate date = query.date();
        RequestedAvailability requestedAvailability = date == null
                ? null
                : RequestedAvailability.evaluate(
                        date,
                        query.time(),
                        openingHours.getOrDefault(date.getDayOfWeek(), List.of()),
                        repository.findClosure(establishmentId, date).orElse(null));

        return new AvailabilitySnapshot(
                establishmentId.value(), weeklyOpeningHours, upcomingClosures, requestedAvailability);
    }
}
