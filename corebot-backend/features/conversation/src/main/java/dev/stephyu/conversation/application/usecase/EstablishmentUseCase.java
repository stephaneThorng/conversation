package dev.stephyu.conversation.application.usecase;

import dev.stephyu.conversation.domain.EstablishmentId;
import dev.stephyu.conversation.domain.establishment.EstablishmentInfo;
import java.util.Optional;
import org.jspecify.annotations.NullMarked;

@NullMarked
public interface EstablishmentUseCase {

    /** Returns the public information localized in {@code language} (fr, en...; blank means English). */
    Optional<EstablishmentInfo> getEstablishmentInfo(EstablishmentId establishmentId, String language);
}
