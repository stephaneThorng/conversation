package dev.stephyu.conversation.adapter.outbound.persistence.postgres;

import static dev.stephyu.conversation.jooq.generated.Tables.RESTAURANT_CLOSURE;
import static dev.stephyu.conversation.jooq.generated.Tables.RESTAURANT_OPENING_HOURS;

import dev.stephyu.conversation.application.port.outbound.RestaurantAvailabilityRepositoryPort;
import dev.stephyu.conversation.domain.EstablishmentId;
import dev.stephyu.conversation.domain.availability.Closure;
import dev.stephyu.conversation.domain.availability.OpeningSlot;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.jooq.DSLContext;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class PostgresRestaurantAvailabilityRepository implements RestaurantAvailabilityRepositoryPort {

    private static final Duration CACHE_TTL = Duration.ofMinutes(10);

    private final DSLContext dsl;
    private final ConcurrentHashMap<UUID, CachedWeeklyOpeningHours> weeklyOpeningHoursCache = new ConcurrentHashMap<>();

    public PostgresRestaurantAvailabilityRepository(DSLContext dsl) {
        this.dsl = Objects.requireNonNull(dsl, "dsl must not be null");
    }

    @Override
    public Map<DayOfWeek, List<OpeningSlot>> loadWeeklyOpeningHours(EstablishmentId establishmentId) {
        UUID id = PostgresIds.toUuid(establishmentId);
        return weeklyOpeningHoursCache.compute(id, (key, existing) -> {
            if (existing != null && !existing.isExpired()) {
                return existing;
            }
            return new CachedWeeklyOpeningHours(fetchWeeklyOpeningHours(key));
        }).value();
    }

    @Override
    public List<Closure> loadClosuresFrom(EstablishmentId establishmentId, LocalDate from) {
        return dsl.select(RESTAURANT_CLOSURE.CLOSURE_DATE, RESTAURANT_CLOSURE.REASON)
                .from(RESTAURANT_CLOSURE)
                .where(RESTAURANT_CLOSURE.ESTABLISHMENT_ID.eq(PostgresIds.toUuid(establishmentId)))
                .and(RESTAURANT_CLOSURE.ACTIVE.isTrue())
                .and(RESTAURANT_CLOSURE.CLOSURE_DATE.ge(from))
                .orderBy(RESTAURANT_CLOSURE.CLOSURE_DATE.asc())
                .fetch(record -> new Closure(
                        record.get(RESTAURANT_CLOSURE.CLOSURE_DATE),
                        record.get(RESTAURANT_CLOSURE.REASON)));
    }

    @Override
    public Optional<Closure> findClosure(EstablishmentId establishmentId, LocalDate date) {
        return dsl.select(RESTAURANT_CLOSURE.CLOSURE_DATE, RESTAURANT_CLOSURE.REASON)
                .from(RESTAURANT_CLOSURE)
                .where(RESTAURANT_CLOSURE.ESTABLISHMENT_ID.eq(PostgresIds.toUuid(establishmentId)))
                .and(RESTAURANT_CLOSURE.ACTIVE.isTrue())
                .and(RESTAURANT_CLOSURE.CLOSURE_DATE.eq(date))
                .fetchOptional(record -> new Closure(
                        record.get(RESTAURANT_CLOSURE.CLOSURE_DATE),
                        record.get(RESTAURANT_CLOSURE.REASON)));
    }

    private Map<DayOfWeek, List<OpeningSlot>> fetchWeeklyOpeningHours(UUID establishmentId) {
        Map<DayOfWeek, List<OpeningSlot>> openingHoursByDay = new EnumMap<>(DayOfWeek.class);
        dsl.select(
                        RESTAURANT_OPENING_HOURS.DAY_OF_WEEK,
                        RESTAURANT_OPENING_HOURS.OPEN_TIME,
                        RESTAURANT_OPENING_HOURS.CLOSE_TIME)
                .from(RESTAURANT_OPENING_HOURS)
                .where(RESTAURANT_OPENING_HOURS.ESTABLISHMENT_ID.eq(establishmentId))
                .and(RESTAURANT_OPENING_HOURS.ACTIVE.isTrue())
                .orderBy(RESTAURANT_OPENING_HOURS.DAY_OF_WEEK.asc(),
                        RESTAURANT_OPENING_HOURS.OPEN_TIME.asc(),
                        RESTAURANT_OPENING_HOURS.CLOSE_TIME.asc())
                .fetch()
                .forEach(record -> openingHoursByDay
                        .computeIfAbsent(
                                DayOfWeek.of(record.get(RESTAURANT_OPENING_HOURS.DAY_OF_WEEK)),
                                ignored -> new ArrayList<>())
                        .add(new OpeningSlot(
                                record.get(RESTAURANT_OPENING_HOURS.OPEN_TIME),
                                record.get(RESTAURANT_OPENING_HOURS.CLOSE_TIME))));

        openingHoursByDay.replaceAll((day, slots) -> List.copyOf(slots));
        return Map.copyOf(openingHoursByDay);
    }

    private record CachedWeeklyOpeningHours(Map<DayOfWeek, List<OpeningSlot>> value, Instant loadedAt) {
        private CachedWeeklyOpeningHours(Map<DayOfWeek, List<OpeningSlot>> value) {
            this(value, Instant.now());
        }

        private boolean isExpired() {
            return Instant.now().isAfter(loadedAt.plus(CACHE_TTL));
        }
    }
}
