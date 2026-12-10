package dev.stephyu.conversation.adapter.inbound.llm;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import dev.stephyu.conversation.application.usecase.EstablishmentUseCase;
import dev.stephyu.conversation.domain.EstablishmentId;
import dev.stephyu.conversation.domain.establishment.EstablishmentInfo;
import java.util.Objects;
import org.jspecify.annotations.NullMarked;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@NullMarked
public final class EstablishmentTools {

    private static final Logger LOGGER = LoggerFactory.getLogger(EstablishmentTools.class);
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private final EstablishmentUseCase establishments;

    public EstablishmentTools(EstablishmentUseCase establishments) {
        this.establishments = Objects.requireNonNull(establishments, "establishments must not be null");
    }

    @Tool("Returns the main public information of the current establishment. " +
            "Use when the user asks about the restaurant name, description, address, amenities, facts, or whether reservations are available.")
    public String getEstablishmentInfo(
            @P("Establishment identifier (UUID) from the context") String establishmentId,
            @P("User language code, e.g. fr, en, de") String language) {
        try {
            return establishments.getEstablishmentInfo(EstablishmentId.of(establishmentId), language)
                    .map(EstablishmentTools::serialize)
                    .orElse("No establishment information is available for this establishment.");
        } catch (Exception exception) {
            LOGGER.error("Tool getEstablishmentInfo: unexpected error, establishmentId={}", establishmentId, exception);
            return "An unexpected error occurred while loading the establishment information. Please try again.";
        }
    }

    private static String serialize(EstablishmentInfo info) {
        try {
            return OBJECT_MAPPER.writeValueAsString(info);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Failed to serialize establishment information", exception);
        }
    }
}
