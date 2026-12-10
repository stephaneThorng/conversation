package dev.stephyu.conversation.adapter.inbound.llm;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import dev.stephyu.conversation.application.usecase.ReservationUseCase;
import dev.stephyu.conversation.application.usecase.ReservationUseCase.CheckCapacityQuery;
import dev.stephyu.conversation.application.usecase.ReservationUseCase.CreateReservationCommand;
import dev.stephyu.conversation.application.usecase.ReservationUseCase.CreateReservationResult;
import dev.stephyu.conversation.application.usecase.ReservationUseCase.ReservationLookup;
import dev.stephyu.conversation.domain.EstablishmentId;
import dev.stephyu.conversation.domain.reservation.CapacityDecision;
import dev.stephyu.conversation.domain.reservation.ReservationReference;
import dev.stephyu.conversation.domain.reservation.ReservationSummary;
import dev.stephyu.conversation.domain.reservation.Table;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import org.jspecify.annotations.NullMarked;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * LLM-callable tools for reservations: the LLM drives them, they drive {@link ReservationUseCase}.
 * establishmentId and channelUserId are passed explicitly by the LLM on every call
 * so a single instance serves all establishments and users.
 * channelUserId ensures a user can only access their own reservations.
 */
@NullMarked
public final class ReservationTools {

    private static final Logger LOGGER = LoggerFactory.getLogger(ReservationTools.class);
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    private static final String INVALID_REQUEST = "invalid_reservation_request";

    private final ReservationUseCase reservations;

    public ReservationTools(ReservationUseCase reservations) {
        this.reservations = Objects.requireNonNull(reservations, "reservations must not be null");
    }

    @Tool("Creates a table reservation. Call only after the user has confirmed all details. " +
            "Returns the reservation reference number on success, or an error message on failure.")
    public String createReservation(
            @P("Establishment identifier (UUID) from the context") String establishmentId,
            @P("Channel user identifier from the context (e.g. phone number or platform user ID)") String channelUserId,
            @P("Customer name for the reservation") String customerName,
            @P("Reservation date in ISO format: YYYY-MM-DD") String date,
            @P("Reservation time in ISO format: HH:mm") String time,
            @P("Number of people (positive integer)") int peopleCount) {
        LOGGER.info("Tool createReservation: establishmentId={}, channelUserId={}, customerName={}, date={}, time={}, peopleCount={}",
                establishmentId, channelUserId, customerName, date, time, peopleCount);
        try {
            var command = new CreateReservationCommand(
                    EstablishmentId.of(establishmentId),
                    channelUserId,
                    customerName,
                    LocalDate.parse(date),
                    LocalTime.parse(time),
                    peopleCount);
            return switch (reservations.createReservation(command)) {
                case CreateReservationResult.Created created -> {
                    LOGGER.info("Tool createReservation: success, establishmentId={}, channelUserId={}, reference={}",
                            establishmentId, channelUserId, created.reference().value());
                    yield "Reservation created successfully. Reference number: " + created.reference().value();
                }
                case CreateReservationResult.Rejected rejected -> {
                    LOGGER.warn("Tool createReservation: failure, establishmentId={}, channelUserId={}, reason={}",
                            establishmentId, channelUserId, rejected.reason().code());
                    yield "Failed to create reservation: " + rejected.reason().code();
                }
            };
        } catch (DateTimeParseException e) {
            LOGGER.warn("Tool createReservation: invalid date/time format: date={}, time={}", date, time);
            return "Invalid date or time format. Please use YYYY-MM-DD for date and HH:mm for time.";
        } catch (IllegalArgumentException e) {
            LOGGER.warn("Tool createReservation: invalid request: {}", e.getMessage());
            return "Failed to create reservation: " + INVALID_REQUEST;
        } catch (Exception e) {
            LOGGER.error("Tool createReservation: unexpected error", e);
            return "An unexpected error occurred while creating the reservation. Please try again.";
        }
    }

    @Tool("Checks whether a reservation can be created before confirmation. " +
            "Use after opening hours have been verified and before calling createReservation. " +
            "Returns structured JSON with canReserve, reason, availableSeats, and suggested alternatives.")
    public String checkReservationCapacity(
            @P("Establishment identifier (UUID) from the context") String establishmentId,
            @P("Reservation date in ISO format: YYYY-MM-DD") String date,
            @P("Reservation time in ISO format: HH:mm") String time,
            @P("Number of people (positive integer)") int peopleCount) {
        LOGGER.info("Tool checkReservationCapacity: establishmentId={}, date={}, time={}, peopleCount={}",
                establishmentId, date, time, peopleCount);
        try {
            CapacityDecision decision = reservations.checkCapacity(new CheckCapacityQuery(
                    EstablishmentId.of(establishmentId), LocalDate.parse(date), LocalTime.parse(time), peopleCount));
            String payload = OBJECT_MAPPER.writeValueAsString(CapacityCheckPayload.from(decision));
            LOGGER.info("Tool checkReservationCapacity: success, establishmentId={}, payload_size={}",
                    establishmentId, payload.length());
            return payload;
        } catch (DateTimeParseException e) {
            LOGGER.warn("Tool checkReservationCapacity: invalid date/time format: date={}, time={}", date, time);
            return serializeFailure(peopleCount, "invalid_date_or_time");
        } catch (IllegalArgumentException e) {
            LOGGER.warn("Tool checkReservationCapacity: invalid request: {}", e.getMessage());
            return serializeFailure(peopleCount, INVALID_REQUEST);
        } catch (JsonProcessingException e) {
            LOGGER.error("Tool checkReservationCapacity: failed to serialize capacity result", e);
            return serializeFailure(peopleCount, "serialization_error");
        } catch (Exception e) {
            LOGGER.error("Tool checkReservationCapacity: unexpected error", e);
            return serializeFailure(peopleCount, "unexpected_error");
        }
    }

    @Tool("Checks the status of an existing reservation by its reference number. " +
            "Returns reservation details on success, or an error message if not found.")
    public String checkReservation(
            @P("Establishment identifier (UUID) from the context") String establishmentId,
            @P("Channel user identifier from the context (e.g. phone number or platform user ID)") String channelUserId,
            @P("Reservation reference number (e.g. A1B2C3D4)") String referenceNumber) {
        LOGGER.info("Tool checkReservation: establishmentId={}, channelUserId={}, referenceNumber={}",
                establishmentId, channelUserId, referenceNumber);
        try {
            Optional<ReservationSummary> found =
                    reservations.findReservation(lookup(establishmentId, referenceNumber, channelUserId));
            if (found.isEmpty()) {
                return "No reservation found with reference number: " + referenceNumber;
            }
            ReservationSummary summary = found.get();
            return "Reservation found: reference=" + summary.reference().value()
                    + ", name=" + summary.reservationName()
                    + ", date=" + summary.date()
                    + ", time=" + summary.time()
                    + ", people=" + summary.peopleCount();
        } catch (IllegalArgumentException e) {
            LOGGER.warn("Tool checkReservation: invalid request: {}", e.getMessage());
            return "No reservation found with reference number: " + referenceNumber;
        } catch (Exception e) {
            LOGGER.error("Tool checkReservation: unexpected error", e);
            return "An unexpected error occurred while looking up the reservation. Please try again.";
        }
    }

    @Tool("Cancels an existing reservation by its reference number. " +
            "Call only after the user has confirmed the cancellation. " +
            "Returns a success message or an error if the reservation was not found.")
    public String cancelReservation(
            @P("Establishment identifier (UUID) from the context") String establishmentId,
            @P("Channel user identifier from the context (e.g. phone number or platform user ID)") String channelUserId,
            @P("Reservation reference number to cancel (e.g. A1B2C3D4)") String referenceNumber) {
        LOGGER.info("Tool cancelReservation: establishmentId={}, channelUserId={}, referenceNumber={}",
                establishmentId, channelUserId, referenceNumber);
        try {
            ReservationLookup lookup = lookup(establishmentId, referenceNumber, channelUserId);
            if (reservations.cancelReservation(lookup)) {
                LOGGER.info("Tool cancelReservation: success, establishmentId={}, channelUserId={}, reference={}",
                        establishmentId, channelUserId, lookup.reference().value());
                return "Reservation " + lookup.reference().value() + " has been successfully cancelled.";
            }
            LOGGER.warn("Tool cancelReservation: not found, establishmentId={}, channelUserId={}, reference={}",
                    establishmentId, channelUserId, lookup.reference().value());
            return "Failed to cancel reservation: not_found";
        } catch (IllegalArgumentException e) {
            LOGGER.warn("Tool cancelReservation: invalid request: {}", e.getMessage());
            return "Failed to cancel reservation: " + INVALID_REQUEST;
        } catch (Exception e) {
            LOGGER.error("Tool cancelReservation: unexpected error", e);
            return "An unexpected error occurred while cancelling the reservation. Please try again.";
        }
    }

    private static ReservationLookup lookup(String establishmentId, String referenceNumber, String channelUserId) {
        return new ReservationLookup(
                EstablishmentId.of(establishmentId), ReservationReference.of(referenceNumber), channelUserId);
    }

    private static String serializeFailure(int peopleCount, String reason) {
        try {
            return OBJECT_MAPPER.writeValueAsString(CapacityCheckPayload.failure(peopleCount, reason));
        } catch (JsonProcessingException exception) {
            return "{\"canReserve\":false,\"reason\":\"" + reason + "\"}";
        }
    }

    /** JSON contract of {@link #checkReservationCapacity}, read by the LLM. */
    record CapacityCheckPayload(
            boolean canReserve,
            String reason,
            int requestedPeopleCount,
            int reservationDurationMinutes,
            int availableSeats,
            int requiredTables,
            boolean canMergeTables,
            List<String> selectedTableNumbers,
            List<String> suggestedAlternatives) {

        static CapacityCheckPayload from(CapacityDecision decision) {
            return switch (decision) {
                case CapacityDecision.Accepted accepted -> new CapacityCheckPayload(
                        true,
                        "ok",
                        accepted.requestedPeopleCount(),
                        accepted.reservationDurationMinutes(),
                        accepted.availableSeats(),
                        accepted.tables().size(),
                        accepted.canMergeTables(),
                        accepted.tables().stream().map(Table::tableNumber).toList(),
                        List.of());
                case CapacityDecision.Rejected rejected -> new CapacityCheckPayload(
                        false,
                        rejected.reason().code(),
                        rejected.requestedPeopleCount(),
                        rejected.reservationDurationMinutes(),
                        rejected.availableSeats(),
                        0,
                        rejected.canMergeTables(),
                        List.of(),
                        rejected.suggestedAlternatives());
            };
        }

        static CapacityCheckPayload failure(int peopleCount, String reason) {
            return new CapacityCheckPayload(false, reason, peopleCount, 0, 0, 0, false, List.of(), List.of());
        }
    }
}
