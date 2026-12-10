package dev.stephyu.conversation.adapter.outbound.persistence.postgres;

import static dev.stephyu.conversation.jooq.generated.Tables.ESTABLISHMENT;
import static dev.stephyu.conversation.jooq.generated.Tables.RESTAURANT_RESERVATION_CONFIG;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.stephyu.conversation.application.port.outbound.EstablishmentRepositoryPort;
import dev.stephyu.conversation.domain.EstablishmentId;
import dev.stephyu.conversation.domain.establishment.EstablishmentInfo;
import dev.stephyu.conversation.domain.establishment.Location;
import java.io.IOException;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import org.jooq.DSLContext;
import org.jooq.JSON;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class PostgresEstablishmentRepository implements EstablishmentRepositoryPort {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    private static final TypeReference<Map<String, String>> TRANSLATIONS_TYPE = new TypeReference<>() {};

    private final DSLContext dsl;

    public PostgresEstablishmentRepository(DSLContext dsl) {
        this.dsl = Objects.requireNonNull(dsl, "dsl must not be null");
    }

    @Override
    public Optional<EstablishmentInfo> findInfo(EstablishmentId establishmentId, String language) {
        UUID id = PostgresIds.toUuid(establishmentId);
        return dsl.select(
                        ESTABLISHMENT.ID,
                        ESTABLISHMENT.CODE,
                        ESTABLISHMENT.DEFAULT_LOCALE,
                        ESTABLISHMENT.NAME,
                        ESTABLISHMENT.DESCRIPTION_TRANSLATIONS,
                        ESTABLISHMENT.FACT_TRANSLATIONS,
                        ESTABLISHMENT.ADDRESS_LINE1,
                        ESTABLISHMENT.ADDRESS_LINE2,
                        ESTABLISHMENT.POSTAL_CODE,
                        ESTABLISHMENT.CITY,
                        ESTABLISHMENT.COUNTRY_CODE,
                        ESTABLISHMENT.LATITUDE,
                        ESTABLISHMENT.LONGITUDE)
                .from(ESTABLISHMENT)
                .where(ESTABLISHMENT.ID.eq(id))
                .fetchOptional(record -> new EstablishmentInfo(
                        record.get(ESTABLISHMENT.ID).toString(),
                        record.get(ESTABLISHMENT.CODE),
                        record.get(ESTABLISHMENT.NAME),
                        record.get(ESTABLISHMENT.DEFAULT_LOCALE),
                        localized(record.get(ESTABLISHMENT.DESCRIPTION_TRANSLATIONS), language),
                        localized(record.get(ESTABLISHMENT.FACT_TRANSLATIONS), language),
                        new Location(
                                record.get(ESTABLISHMENT.ADDRESS_LINE1),
                                record.get(ESTABLISHMENT.ADDRESS_LINE2),
                                record.get(ESTABLISHMENT.POSTAL_CODE),
                                record.get(ESTABLISHMENT.CITY),
                                record.get(ESTABLISHMENT.COUNTRY_CODE),
                                record.get(ESTABLISHMENT.LATITUDE),
                                record.get(ESTABLISHMENT.LONGITUDE)),
                        isReservable(id)));
    }

    private boolean isReservable(UUID establishmentId) {
        return dsl.fetchExists(
                RESTAURANT_RESERVATION_CONFIG,
                RESTAURANT_RESERVATION_CONFIG.ESTABLISHMENT_ID.eq(establishmentId));
    }

    private static String localized(@Nullable JSON json, String language) {
        Map<String, String> translations = decodeTranslations(json);
        String result = translations.get(language);
        if (result != null) {
            return result;
        }
        result = translations.get("en");
        if (result != null) {
            return result;
        }
        return translations.values().stream().findFirst().orElse("");
    }

    private static Map<String, String> decodeTranslations(@Nullable JSON json) {
        if (json == null || json.data().isBlank()) {
            return Map.of();
        }
        try {
            return OBJECT_MAPPER.readValue(json.data(), TRANSLATIONS_TYPE);
        } catch (IOException exception) {
            throw new IllegalStateException("Failed to decode JSON translations", exception);
        }
    }
}
