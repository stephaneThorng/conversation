package dev.stephyu.conversation.application.port.outbound;

import java.util.function.Supplier;
import org.jspecify.annotations.NullMarked;

/** Runs work atomically: every repository call made inside {@code work} shares one transaction. */
@NullMarked
public interface TransactionPort {

    <T> T inTransaction(Supplier<T> work);
}
