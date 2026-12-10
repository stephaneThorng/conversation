package dev.stephyu.conversation.adapter.outbound.persistence.postgres;

import dev.stephyu.conversation.domain.EstablishmentId;
import java.util.UUID;
import org.jspecify.annotations.NullMarked;

@NullMarked
final class PostgresIds {

    private PostgresIds() {
    }

    /** @throws IllegalArgumentException when the identifier is not a UUID */
    static UUID toUuid(EstablishmentId establishmentId) {
        return UUID.fromString(establishmentId.value().trim());
    }
}
