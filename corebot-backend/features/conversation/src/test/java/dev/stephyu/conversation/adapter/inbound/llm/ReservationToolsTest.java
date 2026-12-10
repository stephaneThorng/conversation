package dev.stephyu.conversation.adapter.inbound.llm;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.stephyu.conversation.application.usecase.ReservationUseCase;
import dev.stephyu.conversation.domain.reservation.CapacityDecision;
import dev.stephyu.conversation.domain.reservation.RejectionReason;
import dev.stephyu.conversation.domain.reservation.ReservationReference;
import dev.stephyu.conversation.domain.reservation.ReservationSummary;
import dev.stephyu.conversation.domain.reservation.Table;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;

final class ReservationToolsTest {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    private static final String ESTABLISHMENT_ID = "7a1e3d5c-9b2f-4e8a-bc10-3f42aee7c201";

    private final StubReservationUseCase useCase = new StubReservationUseCase();
    private final ReservationTools tools = new ReservationTools(useCase);

    @Test
    void shouldSerializeAnAcceptedCapacityCheck() throws Exception {
        useCase.decision = new CapacityDecision.Accepted(4, 120, 8, true, List.of(
                new Table(UUID.randomUUID(), "T01", 4, true),
                new Table(UUID.randomUUID(), "T02", 4, true)));

        JsonNode json = OBJECT_MAPPER.readTree(tools.checkReservationCapacity(ESTABLISHMENT_ID, "2026-06-03", "13:00", 4));

        assertTrue(json.get("canReserve").asBoolean());
        assertEquals("ok", json.get("reason").asText());
        assertEquals(4, json.get("requestedPeopleCount").asInt());
        assertEquals(120, json.get("reservationDurationMinutes").asInt());
        assertEquals(8, json.get("availableSeats").asInt());
        assertEquals(2, json.get("requiredTables").asInt());
        assertTrue(json.get("canMergeTables").asBoolean());
        assertEquals("T01", json.get("selectedTableNumbers").get(0).asText());
        assertEquals(0, json.get("suggestedAlternatives").size());
    }

    @Test
    void shouldSerializeARejectedCapacityCheckWithItsReasonCode() throws Exception {
        useCase.decision = new CapacityDecision.Rejected(
                RejectionReason.OUTSIDE_OPENING_HOURS, 2, 120, 0, true, List.of("18:30-23:00"));

        JsonNode json = OBJECT_MAPPER.readTree(tools.checkReservationCapacity(ESTABLISHMENT_ID, "2026-06-03", "13:00", 2));

        assertFalse(json.get("canReserve").asBoolean());
        assertEquals("outside_opening_hours", json.get("reason").asText());
        assertEquals(0, json.get("requiredTables").asInt());
        assertEquals("18:30-23:00", json.get("suggestedAlternatives").get(0).asText());
    }

    @Test
    void shouldReturnStructuredFailureForInvalidDate() throws Exception {
        JsonNode json = OBJECT_MAPPER.readTree(tools.checkReservationCapacity(ESTABLISHMENT_ID, "bad-date", "13:00", 4));

        assertFalse(json.get("canReserve").asBoolean());
        assertEquals("invalid_date_or_time", json.get("reason").asText());
        assertEquals(4, json.get("requestedPeopleCount").asInt());
    }

    @Test
    void shouldReturnTheReferenceOfACreatedReservation() {
        useCase.createResult = new ReservationUseCase.CreateReservationResult.Created(ReservationReference.of("A1B2C3D4"));

        String message = tools.createReservation(ESTABLISHMENT_ID, "channel-user-1", " Alice ", "2026-06-03", "19:00", 2);

        assertEquals("Reservation created successfully. Reference number: A1B2C3D4", message);
        ReservationUseCase.CreateReservationCommand command = useCase.lastCommand;
        assertNotNull(command);
        assertEquals("Alice", command.reservationName());
        assertEquals(LocalDate.of(2026, 6, 3), command.date());
        assertEquals(LocalTime.of(19, 0), command.time());
    }

    @Test
    void shouldReturnTheRejectionCodeOfARefusedReservation() {
        useCase.createResult = new ReservationUseCase.CreateReservationResult.Rejected(RejectionReason.NO_CAPACITY);

        String message = tools.createReservation(ESTABLISHMENT_ID, "channel-user-1", "Alice", "2026-06-03", "19:00", 2);

        assertEquals("Failed to create reservation: no_capacity", message);
    }

    @Test
    void shouldReportAnInvalidRequestWithoutCallingTheUseCase() {
        String message = tools.createReservation(ESTABLISHMENT_ID, "channel-user-1", "  ", "2026-06-03", "19:00", 2);

        assertEquals("Failed to create reservation: invalid_reservation_request", message);
        assertEquals(null, useCase.lastCommand);
    }

    @Test
    void shouldNormalizeTheReferenceAndReportCancellationOutcome() {
        useCase.cancelResult = true;
        assertEquals("Reservation A1B2C3D4 has been successfully cancelled.",
                tools.cancelReservation(ESTABLISHMENT_ID, "channel-user-1", " a1b2c3d4 "));

        useCase.cancelResult = false;
        assertEquals("Failed to cancel reservation: not_found",
                tools.cancelReservation(ESTABLISHMENT_ID, "channel-user-1", "a1b2c3d4"));
    }

    @Test
    void shouldDescribeAFoundReservation() {
        useCase.summary = new ReservationSummary(
                ReservationReference.of("A1B2C3D4"), "Alice", LocalDate.of(2026, 6, 3), LocalTime.of(19, 0), 2);

        assertEquals("Reservation found: reference=A1B2C3D4, name=Alice, date=2026-06-03, time=19:00, people=2",
                tools.checkReservation(ESTABLISHMENT_ID, "channel-user-1", "a1b2c3d4"));
    }

    private static final class StubReservationUseCase implements ReservationUseCase {
        private CapacityDecision decision =
                new CapacityDecision.Rejected(RejectionReason.NO_CAPACITY, 0, 0, 0, false, List.of());
        private CreateReservationResult createResult = new CreateReservationResult.Rejected(RejectionReason.NO_CAPACITY);
        private @Nullable CreateReservationCommand lastCommand;
        private @Nullable ReservationSummary summary;
        private boolean cancelResult;

        @Override
        public CreateReservationResult createReservation(CreateReservationCommand command) {
            lastCommand = command;
            return createResult;
        }

        @Override
        public CapacityDecision checkCapacity(CheckCapacityQuery query) {
            return decision;
        }

        @Override
        public Optional<ReservationSummary> findReservation(ReservationLookup lookup) {
            return Optional.ofNullable(summary);
        }

        @Override
        public boolean cancelReservation(ReservationLookup lookup) {
            return cancelResult;
        }
    }
}
