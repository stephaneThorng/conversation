package dev.stephyu.conversation.adapter.inbound.llm;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import dev.stephyu.conversation.application.usecase.OpeningHoursUseCase;
import dev.stephyu.conversation.application.usecase.OpeningHoursUseCase.OpeningHoursQuery;
import dev.stephyu.conversation.domain.EstablishmentId;
import dev.stephyu.conversation.domain.availability.AvailabilitySnapshot;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.Objects;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@NullMarked
public final class OpeningHoursTools {

    private static final Logger LOGGER = LoggerFactory.getLogger(OpeningHoursTools.class);
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    private static final String UNEXPECTED_ERROR =
            "An unexpected error occurred while loading the opening hours information. Please try again.";

    private final OpeningHoursUseCase openingHours;

    public OpeningHoursTools(OpeningHoursUseCase openingHours) {
        this.openingHours = Objects.requireNonNull(openingHours, "openingHours must not be null");
    }

    @Tool("Returns the opening hours and exceptional closures for the current establishment. " +
            "Use when the user asks about opening hours, closures, availability, or whether a specific date/time is open. " +
            "Pass blank date and time if you only need the general weekly schedule.")
    public String getOpeningHours(
            @P("Establishment identifier (UUID) from the context") String establishmentId,
            @P("Requested date in ISO format YYYY-MM-DD, or blank if not checking a specific date") String date,
            @P("Requested time in ISO format HH:mm, or blank if not checking a specific time") String time) {
        LOGGER.info("Tool getOpeningHours: establishmentId={}, date={}, time={}", establishmentId, date, time);
        try {
            LocalDate parsedDate = parseDate(date);
            LocalTime parsedTime = parseTime(time);
            if (parsedTime != null && parsedDate == null) {
                return "Invalid opening hours request: a time can only be checked when a date is provided.";
            }

            AvailabilitySnapshot snapshot = openingHours.getOpeningHours(
                    new OpeningHoursQuery(EstablishmentId.of(establishmentId), parsedDate, parsedTime));
            String payload = OBJECT_MAPPER.writeValueAsString(snapshot);
            LOGGER.info("Tool getOpeningHours: success, establishmentId={}, payload_size={}", establishmentId, payload.length());
            return payload;
        } catch (DateTimeParseException exception) {
            LOGGER.warn("Tool getOpeningHours: invalid date/time format, date={}, time={}", date, time);
            return "Invalid date or time format. Please use YYYY-MM-DD for date and HH:mm for time.";
        } catch (JsonProcessingException exception) {
            LOGGER.error("Tool getOpeningHours: failed to serialize opening hours snapshot", exception);
            return UNEXPECTED_ERROR;
        } catch (Exception exception) {
            LOGGER.error("Tool getOpeningHours: unexpected error", exception);
            return UNEXPECTED_ERROR;
        }
    }

    private static @Nullable LocalDate parseDate(@Nullable String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return LocalDate.parse(value.trim());
    }

    private static @Nullable LocalTime parseTime(@Nullable String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return LocalTime.parse(value.trim());
    }
}
