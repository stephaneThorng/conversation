package dev.stephyu.conversation.adapter.outbound.persistence.postgres;

import static dev.stephyu.conversation.jooq.generated.Tables.RESTAURANT_CLOSURE;
import static dev.stephyu.conversation.jooq.generated.Tables.RESTAURANT_OPENING_HOURS;
import static dev.stephyu.conversation.jooq.generated.Tables.RESTAURANT_RESERVATION;
import static dev.stephyu.conversation.jooq.generated.Tables.RESTAURANT_RESERVATION_CONFIG;
import static dev.stephyu.conversation.jooq.generated.Tables.RESTAURANT_RESERVATION_TABLE_MAP;
import static dev.stephyu.conversation.jooq.generated.Tables.RESTAURANT_TABLE;

import dev.stephyu.conversation.application.port.outbound.ReservationRepositoryPort;
import dev.stephyu.conversation.domain.EstablishmentId;
import dev.stephyu.conversation.domain.availability.Closure;
import dev.stephyu.conversation.domain.availability.OpeningSlot;
import dev.stephyu.conversation.domain.reservation.CapacitySnapshot;
import dev.stephyu.conversation.domain.reservation.ExistingReservation;
import dev.stephyu.conversation.domain.reservation.NewReservation;
import dev.stephyu.conversation.domain.reservation.ReservationConfig;
import dev.stephyu.conversation.domain.reservation.ReservationReference;
import dev.stephyu.conversation.domain.reservation.ReservationSummary;
import dev.stephyu.conversation.domain.reservation.Table;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import org.jooq.DSLContext;
import org.jooq.Record4;
import org.jooq.ResultQuery;
import org.jooq.SelectConditionStep;
import org.jooq.impl.DSL;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class PostgresReservationRepository implements ReservationRepositoryPort {

    private static final String STATUS_PENDING = "PENDING";
    private static final String STATUS_CONFIRMED = "CONFIRMED";
    private static final String STATUS_CANCELLED = "CANCELLED";

    private final DSLContext dsl;

    public PostgresReservationRepository(DSLContext dsl) {
        this.dsl = Objects.requireNonNull(dsl, "dsl must not be null");
    }

    @Override
    public CapacitySnapshot loadCapacitySnapshot(EstablishmentId establishmentId, LocalDate date, boolean lockForBooking) {
        UUID id = PostgresIds.toUuid(establishmentId);
        Optional<ReservationConfig> config = loadReservationConfig(id);
        if (config.isEmpty()) {
            return CapacitySnapshot.withoutConfig();
        }
        // The lock must be taken before the reservations are read: under READ COMMITTED, the query that
        // follows then sees any booking committed by the transaction that held the lock before us.
        List<Table> tables = loadTables(id, lockForBooking);
        return new CapacitySnapshot(
                config.get(),
                loadClosure(id, date).orElse(null),
                loadOpeningSlots(id, date),
                tables,
                loadActiveReservations(id, date));
    }

    @Override
    public boolean referenceExists(ReservationReference reference) {
        return dsl.fetchExists(RESTAURANT_RESERVATION, RESTAURANT_RESERVATION.REFERENCE_NUMBER.eq(reference.value()));
    }

    @Override
    public void insert(NewReservation reservation) {
        UUID reservationId = UUID.randomUUID();
        dsl.insertInto(RESTAURANT_RESERVATION)
                .set(RESTAURANT_RESERVATION.ID, reservationId)
                .set(RESTAURANT_RESERVATION.ESTABLISHMENT_ID, PostgresIds.toUuid(reservation.establishmentId()))
                .set(RESTAURANT_RESERVATION.REFERENCE_NUMBER, reservation.reference().value())
                .set(RESTAURANT_RESERVATION.CHANNEL_USER_ID, reservation.channelUserId())
                .set(RESTAURANT_RESERVATION.RESERVATION_NAME, reservation.reservationName())
                .set(RESTAURANT_RESERVATION.DATE, reservation.date())
                .set(RESTAURANT_RESERVATION.TIME, reservation.time())
                .set(RESTAURANT_RESERVATION.DURATION_MINUTES, reservation.durationMinutes())
                .set(RESTAURANT_RESERVATION.PEOPLE_COUNT, reservation.peopleCount())
                .set(RESTAURANT_RESERVATION.STATUS, STATUS_PENDING)
                .execute();

        for (Table table : reservation.tables()) {
            dsl.insertInto(RESTAURANT_RESERVATION_TABLE_MAP)
                    .set(RESTAURANT_RESERVATION_TABLE_MAP.RESERVATION_ID, reservationId)
                    .set(RESTAURANT_RESERVATION_TABLE_MAP.TABLE_ID, table.tableId())
                    .execute();
        }
    }

    @Override
    public Optional<ReservationSummary> find(
            EstablishmentId establishmentId, ReservationReference reference, String channelUserId) {
        return dsl.select(
                        RESTAURANT_RESERVATION.REFERENCE_NUMBER,
                        RESTAURANT_RESERVATION.RESERVATION_NAME,
                        RESTAURANT_RESERVATION.DATE,
                        RESTAURANT_RESERVATION.TIME,
                        RESTAURANT_RESERVATION.PEOPLE_COUNT)
                .from(RESTAURANT_RESERVATION)
                .where(RESTAURANT_RESERVATION.ESTABLISHMENT_ID.eq(PostgresIds.toUuid(establishmentId)))
                .and(RESTAURANT_RESERVATION.REFERENCE_NUMBER.eq(reference.value()))
                .and(RESTAURANT_RESERVATION.CHANNEL_USER_ID.eq(channelUserId))
                .and(RESTAURANT_RESERVATION.STATUS.ne(STATUS_CANCELLED))
                .fetchOptional(record -> new ReservationSummary(
                        ReservationReference.of(record.get(RESTAURANT_RESERVATION.REFERENCE_NUMBER)),
                        record.get(RESTAURANT_RESERVATION.RESERVATION_NAME),
                        record.get(RESTAURANT_RESERVATION.DATE),
                        record.get(RESTAURANT_RESERVATION.TIME),
                        record.get(RESTAURANT_RESERVATION.PEOPLE_COUNT)));
    }

    @Override
    public boolean cancel(EstablishmentId establishmentId, ReservationReference reference, String channelUserId) {
        int updatedRows = dsl.update(RESTAURANT_RESERVATION)
                .set(RESTAURANT_RESERVATION.STATUS, STATUS_CANCELLED)
                .set(RESTAURANT_RESERVATION.UPDATED_AT, DSL.currentOffsetDateTime())
                .where(RESTAURANT_RESERVATION.ESTABLISHMENT_ID.eq(PostgresIds.toUuid(establishmentId)))
                .and(RESTAURANT_RESERVATION.REFERENCE_NUMBER.eq(reference.value()))
                .and(RESTAURANT_RESERVATION.CHANNEL_USER_ID.eq(channelUserId))
                .and(RESTAURANT_RESERVATION.STATUS.ne(STATUS_CANCELLED))
                .execute();
        return updatedRows > 0;
    }

    private Optional<ReservationConfig> loadReservationConfig(UUID establishmentId) {
        return dsl.select(
                        RESTAURANT_RESERVATION_CONFIG.RESERVATION_DURATION_MINUTES,
                        RESTAURANT_RESERVATION_CONFIG.ALLOW_TABLE_MERGING,
                        RESTAURANT_RESERVATION_CONFIG.MAX_ADVANCE_DAYS)
                .from(RESTAURANT_RESERVATION_CONFIG)
                .where(RESTAURANT_RESERVATION_CONFIG.ESTABLISHMENT_ID.eq(establishmentId))
                .fetchOptional(record -> new ReservationConfig(
                        record.get(RESTAURANT_RESERVATION_CONFIG.RESERVATION_DURATION_MINUTES),
                        record.get(RESTAURANT_RESERVATION_CONFIG.ALLOW_TABLE_MERGING),
                        record.get(RESTAURANT_RESERVATION_CONFIG.MAX_ADVANCE_DAYS)));
    }

    /** With {@code lock}, takes a row lock on every table of the establishment (SELECT ... FOR UPDATE). */
    private List<Table> loadTables(UUID establishmentId, boolean lock) {
        SelectConditionStep<Record4<UUID, String, Integer, Boolean>> select = dsl.select(
                        RESTAURANT_TABLE.ID,
                        RESTAURANT_TABLE.TABLE_NUMBER,
                        RESTAURANT_TABLE.SEAT_COUNT,
                        RESTAURANT_TABLE.ACTIVE)
                .from(RESTAURANT_TABLE)
                .where(RESTAURANT_TABLE.ESTABLISHMENT_ID.eq(establishmentId));
        ResultQuery<Record4<UUID, String, Integer, Boolean>> query = lock ? select.forUpdate() : select;
        return query.fetch(record -> new Table(
                record.get(RESTAURANT_TABLE.ID),
                record.get(RESTAURANT_TABLE.TABLE_NUMBER),
                record.get(RESTAURANT_TABLE.SEAT_COUNT),
                Boolean.TRUE.equals(record.get(RESTAURANT_TABLE.ACTIVE))));
    }

    private Optional<Closure> loadClosure(UUID establishmentId, LocalDate date) {
        return dsl.select(RESTAURANT_CLOSURE.CLOSURE_DATE, RESTAURANT_CLOSURE.REASON)
                .from(RESTAURANT_CLOSURE)
                .where(RESTAURANT_CLOSURE.ESTABLISHMENT_ID.eq(establishmentId))
                .and(RESTAURANT_CLOSURE.CLOSURE_DATE.eq(date))
                .and(RESTAURANT_CLOSURE.ACTIVE.isTrue())
                .fetchOptional(record -> new Closure(
                        record.get(RESTAURANT_CLOSURE.CLOSURE_DATE),
                        record.get(RESTAURANT_CLOSURE.REASON)));
    }

    private List<OpeningSlot> loadOpeningSlots(UUID establishmentId, LocalDate date) {
        return dsl.select(RESTAURANT_OPENING_HOURS.OPEN_TIME, RESTAURANT_OPENING_HOURS.CLOSE_TIME)
                .from(RESTAURANT_OPENING_HOURS)
                .where(RESTAURANT_OPENING_HOURS.ESTABLISHMENT_ID.eq(establishmentId))
                .and(RESTAURANT_OPENING_HOURS.DAY_OF_WEEK.eq((short) date.getDayOfWeek().getValue()))
                .and(RESTAURANT_OPENING_HOURS.ACTIVE.isTrue())
                .orderBy(RESTAURANT_OPENING_HOURS.OPEN_TIME.asc(), RESTAURANT_OPENING_HOURS.CLOSE_TIME.asc())
                .fetch(record -> new OpeningSlot(
                        record.get(RESTAURANT_OPENING_HOURS.OPEN_TIME),
                        record.get(RESTAURANT_OPENING_HOURS.CLOSE_TIME)));
    }

    private List<ExistingReservation> loadActiveReservations(UUID establishmentId, LocalDate date) {
        return dsl.select(
                        RESTAURANT_RESERVATION_TABLE_MAP.TABLE_ID,
                        RESTAURANT_RESERVATION.DATE,
                        RESTAURANT_RESERVATION.TIME,
                        RESTAURANT_RESERVATION.DURATION_MINUTES)
                .from(RESTAURANT_RESERVATION)
                .join(RESTAURANT_RESERVATION_TABLE_MAP)
                .on(RESTAURANT_RESERVATION_TABLE_MAP.RESERVATION_ID.eq(RESTAURANT_RESERVATION.ID))
                .where(RESTAURANT_RESERVATION.ESTABLISHMENT_ID.eq(establishmentId))
                .and(RESTAURANT_RESERVATION.DATE.eq(date))
                .and(RESTAURANT_RESERVATION.STATUS.in(STATUS_PENDING, STATUS_CONFIRMED))
                .fetch(record -> new ExistingReservation(
                        record.get(RESTAURANT_RESERVATION_TABLE_MAP.TABLE_ID),
                        record.get(RESTAURANT_RESERVATION.DATE),
                        record.get(RESTAURANT_RESERVATION.TIME),
                        record.get(RESTAURANT_RESERVATION.DURATION_MINUTES),
                        true));
    }
}
