package dev.stephyu.conversation.adapter.outbound.persistence.postgres;

import dev.stephyu.conversation.application.port.outbound.TransactionPort;
import java.util.Objects;
import java.util.function.Supplier;
import org.jooq.DSLContext;
import org.jspecify.annotations.NullMarked;

/**
 * Requires a {@link DSLContext} built with a {@code ThreadLocalTransactionProvider}: repositories sharing that
 * same context then join the transaction opened here, on the calling thread.
 */
@NullMarked
public final class JooqTransactionAdapter implements TransactionPort {

    private final DSLContext dsl;

    public JooqTransactionAdapter(DSLContext dsl) {
        this.dsl = Objects.requireNonNull(dsl, "dsl must not be null");
    }

    @Override
    public <T> T inTransaction(Supplier<T> work) {
        Objects.requireNonNull(work, "work must not be null");
        return dsl.transactionResult(work::get);
    }
}
