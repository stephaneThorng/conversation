package dev.stephyu.conversation.application;

import dev.stephyu.conversation.application.port.outbound.EstablishmentRepositoryPort;
import dev.stephyu.conversation.application.usecase.EstablishmentUseCase;
import dev.stephyu.conversation.domain.EstablishmentId;
import dev.stephyu.conversation.domain.establishment.EstablishmentInfo;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class EstablishmentService implements EstablishmentUseCase {

    private static final String DEFAULT_LANGUAGE = "en";

    private final EstablishmentRepositoryPort repository;

    public EstablishmentService(EstablishmentRepositoryPort repository) {
        this.repository = Objects.requireNonNull(repository, "repository must not be null");
    }

    @Override
    public Optional<EstablishmentInfo> getEstablishmentInfo(EstablishmentId establishmentId, String language) {
        Objects.requireNonNull(establishmentId, "establishmentId must not be null");
        String normalizedLanguage = language.isBlank() ? DEFAULT_LANGUAGE : language.trim().toLowerCase(Locale.ROOT);
        return repository.findInfo(establishmentId, normalizedLanguage);
    }
}
