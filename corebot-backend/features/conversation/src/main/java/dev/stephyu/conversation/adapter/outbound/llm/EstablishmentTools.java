package dev.stephyu.conversation.adapter.outbound.llm;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import dev.stephyu.conversation.application.port.outbound.EstablishmentRepositoryPort;
import java.util.Objects;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class EstablishmentTools {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private final EstablishmentRepositoryPort repository;

    public EstablishmentTools(EstablishmentRepositoryPort repository) {
        this.repository = Objects.requireNonNull(repository, "repository must not be null");
    }

    @Tool("Returns the main public information of the current establishment. " +
            "Use when the user asks about the restaurant name, description, address, amenities, facts, or whether reservations are available.")
    public String getEstablishmentInfo(
            @P("Establishment identifier (UUID) from the context") String establishmentId,
            @P("User language code, e.g. fr, en, de") String language) {
        try {
            return repository.findPrincipalInfo(establishmentId, language)
                    .map(this::serialize)
                    .orElse("No establishment information is available for this establishment.");
        } catch (Exception exception) {
            return "An unexpected error occurred while loading the establishment information. Please try again.";
        }
    }

    private String serialize(EstablishmentRepositoryPort.PrincipalInfoSnapshot snapshot) {
        try {
            return OBJECT_MAPPER.writeValueAsString(snapshot);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Failed to serialize establishment information", exception);
        }
    }
}
