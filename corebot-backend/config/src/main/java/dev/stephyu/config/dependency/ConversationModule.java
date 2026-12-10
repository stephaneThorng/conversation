package dev.stephyu.config.dependency;

import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.model.openai.OpenAiChatModel;
import dev.langchain4j.service.AiServices;
import dev.stephyu.config.app.LlmModelConfig;
import dev.stephyu.config.web.HttpEndpoint;
import dev.stephyu.conversation.adapter.inbound.llm.EstablishmentTools;
import dev.stephyu.conversation.adapter.inbound.llm.MenuTools;
import dev.stephyu.conversation.adapter.inbound.llm.OpeningHoursTools;
import dev.stephyu.conversation.adapter.inbound.llm.ReservationTools;
import dev.stephyu.conversation.adapter.inbound.web.SendMessageController;
import dev.stephyu.conversation.adapter.outbound.llm.ConversationAgentAdapter;
import dev.stephyu.conversation.adapter.outbound.llm.ConversationAgentLlm;
import dev.stephyu.conversation.adapter.outbound.llm.TokenUsageLoggingListener;
import dev.stephyu.conversation.adapter.outbound.persistence.InMemoryConversationStateRepository;
import dev.stephyu.conversation.adapter.outbound.persistence.postgres.JooqTransactionAdapter;
import dev.stephyu.conversation.adapter.outbound.persistence.postgres.PostgresEstablishmentRepository;
import dev.stephyu.conversation.adapter.outbound.persistence.postgres.PostgresMenuSearchRepository;
import dev.stephyu.conversation.adapter.outbound.persistence.postgres.PostgresReservationRepository;
import dev.stephyu.conversation.adapter.outbound.persistence.postgres.PostgresRestaurantAvailabilityRepository;
import dev.stephyu.conversation.application.EstablishmentService;
import dev.stephyu.conversation.application.HandleConversationService;
import dev.stephyu.conversation.application.MenuService;
import dev.stephyu.conversation.application.OpeningHoursService;
import dev.stephyu.conversation.application.ReservationService;
import dev.stephyu.conversation.application.port.outbound.ConversationAgentPort;
import dev.stephyu.conversation.application.port.outbound.ConversationStateRepositoryPort;
import dev.stephyu.conversation.application.usecase.EstablishmentUseCase;
import dev.stephyu.conversation.application.usecase.HandleConversationUseCase;
import dev.stephyu.conversation.application.usecase.MenuUseCase;
import dev.stephyu.conversation.application.usecase.OpeningHoursUseCase;
import dev.stephyu.conversation.application.usecase.ReservationUseCase;
import dev.stephyu.conversation.domain.reservation.ReservationPolicy;
import java.time.Clock;
import java.time.ZoneId;
import java.util.List;
import java.util.Objects;
import org.jooq.DSLContext;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class ConversationModule {

    /**
     * Wires the conversation feature.
     *
     * @param dslContext must come from {@code DatabaseBootstrap.createDslContext}, whose thread-local
     *                   transaction provider the reservation transaction relies on
     */
    public List<HttpEndpoint> httpEndpoints(DSLContext dslContext) {
        Objects.requireNonNull(dslContext, "dslContext must not be null");
        LlmModelConfig config = LlmModelConfig.fromEnvironment();
        Clock clock = Clock.system(ZoneId.systemDefault());

        // ── Use cases driven by the LLM tools ──
        ReservationUseCase reservationUseCase = new ReservationService(
                new PostgresReservationRepository(dslContext),
                new JooqTransactionAdapter(dslContext),
                new ReservationPolicy(clock));
        OpeningHoursUseCase openingHoursUseCase =
                new OpeningHoursService(new PostgresRestaurantAvailabilityRepository(dslContext), clock);
        EstablishmentUseCase establishmentUseCase =
                new EstablishmentService(new PostgresEstablishmentRepository(dslContext));
        MenuUseCase menuUseCase = new MenuService(new PostgresMenuSearchRepository(dslContext));

        // ── Inbound LLM adapters: the model calls these ──
        ReservationTools reservationTools = new ReservationTools(reservationUseCase);
        OpeningHoursTools openingHoursTools = new OpeningHoursTools(openingHoursUseCase);
        EstablishmentTools establishmentTools = new EstablishmentTools(establishmentUseCase);
        MenuTools menuTools = new MenuTools(menuUseCase);

        // ── Outbound LLM adapter: single DeepSeek V4 Flash model via OpenAI-compatible API ──
        OpenAiChatModel chatModel = OpenAiChatModel.builder()
                .baseUrl(config.baseUrl())
                .apiKey(config.apiKey())
                .modelName(config.modelName())
                .temperature(0.3)
                .listeners(List.of(new TokenUsageLoggingListener("agent")))
                .build();
        ConversationAgentLlm agentLlm = AiServices.builder(ConversationAgentLlm.class)
                .chatModel(chatModel)
                .chatMemoryProvider(memoryId -> MessageWindowChatMemory.withMaxMessages(20))
                .tools(reservationTools, openingHoursTools, establishmentTools, menuTools)
                .build();
        ConversationAgentPort conversationAgentPort = new ConversationAgentAdapter(agentLlm);

        // ── Conversation use case driven by HTTP ──
        ConversationStateRepositoryPort conversationStateRepository = new InMemoryConversationStateRepository();
        HandleConversationUseCase handleConversationUseCase = new HandleConversationService(
                conversationStateRepository,
                conversationAgentPort);

        SendMessageController sendMessageController = new SendMessageController(handleConversationUseCase);
        return List.of(sendMessageController::register);
    }
}
