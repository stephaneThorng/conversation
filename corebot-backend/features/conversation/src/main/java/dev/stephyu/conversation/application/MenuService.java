package dev.stephyu.conversation.application;

import dev.stephyu.conversation.application.port.outbound.SearchMenuRepositoryPort;
import dev.stephyu.conversation.application.usecase.MenuUseCase;
import dev.stephyu.conversation.domain.menu.MenuItemSearchQuery;
import dev.stephyu.conversation.domain.menu.MenuItemSearchResult;
import dev.stephyu.conversation.domain.menu.MenuSearchQuery;
import dev.stephyu.conversation.domain.menu.MenuSearchResult;
import java.util.List;
import java.util.Objects;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class MenuService implements MenuUseCase {

    private final SearchMenuRepositoryPort repository;

    public MenuService(SearchMenuRepositoryPort repository) {
        this.repository = Objects.requireNonNull(repository, "repository must not be null");
    }

    @Override
    public List<MenuSearchResult> searchMenus(MenuSearchQuery query) {
        return repository.searchMenus(Objects.requireNonNull(query, "query must not be null"));
    }

    @Override
    public List<MenuItemSearchResult> searchMenuItems(MenuItemSearchQuery query) {
        return repository.searchMenuItems(Objects.requireNonNull(query, "query must not be null"));
    }
}
