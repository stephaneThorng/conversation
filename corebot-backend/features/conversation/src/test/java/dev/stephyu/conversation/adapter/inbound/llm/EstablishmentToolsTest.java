package dev.stephyu.conversation.adapter.inbound.llm;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.stephyu.conversation.adapter.outbound.persistence.postgres.PostgresEstablishmentRepository;
import dev.stephyu.conversation.application.EstablishmentService;
import dev.stephyu.conversation.adapter.outbound.persistence.postgres.PostgresReservationRepositoryTestSupport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

final class EstablishmentToolsTest extends PostgresReservationRepositoryTestSupport {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private EstablishmentTools tools;

    @BeforeEach
    void setUpTools() {
        tools = new EstablishmentTools(new EstablishmentService(new PostgresEstablishmentRepository(dsl)));
    }

    @Test
    void shouldReturnMainEstablishmentInformation() throws Exception {
        JsonNode payload = OBJECT_MAPPER.readTree(tools.getEstablishmentInfo(ESTABLISHMENT_UUID.toString(), "fr"));

        assertEquals(ESTABLISHMENT_UUID.toString(), payload.get("establishmentId").asText());
        assertEquals("Chez Alfredo", payload.get("name").asText());
        assertEquals(
                "Un bistrot franco-italien raffine loge au coeur de la vieille ville. Le chef Alfredo marie la chaleur provencale et l'ame italienne - produits honnetes, portions genereuses et une carte des vins qui raconte une histoire.",
                payload.get("description").asText());
        assertTrue(payload.get("facts").asText().contains("Chaises bebe"));
        assertTrue(payload.get("reservable").asBoolean());

        JsonNode location = payload.get("location");
        assertEquals("12 rue des Arts", location.get("addressLine1").asText());
        assertEquals("Paris", location.get("city").asText());
        assertEquals("FR", location.get("countryCode").asText());
    }
}
