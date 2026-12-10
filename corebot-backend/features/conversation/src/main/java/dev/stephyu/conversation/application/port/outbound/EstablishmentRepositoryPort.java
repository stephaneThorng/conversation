package dev.stephyu.conversation.application.port.outbound;

import dev.stephyu.conversation.domain.EstablishmentId;
import dev.stephyu.conversation.domain.establishment.EstablishmentInfo;
import java.util.Optional;
import org.jspecify.annotations.NullMarked;

@NullMarked
public interface EstablishmentRepositoryPort {

    /** Localizes in {@code language} (normalized lower case), falling back to English, then to any translation. */
    Optional<EstablishmentInfo> findInfo(EstablishmentId establishmentId, String language);
}
