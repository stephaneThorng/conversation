package dev.stephyu.conversation.domain.reservation;

import java.util.Locale;
import java.util.UUID;
import org.jspecify.annotations.NullMarked;

/** Short public reference of a reservation, always upper case (e.g. A1B2C3D4). */
@NullMarked
public record ReservationReference(String value) {

    private static final int LENGTH = 8;

    public ReservationReference {
        value = value.trim().toUpperCase(Locale.ROOT);
        if (value.isEmpty()) {
            throw new IllegalArgumentException("referenceNumber must not be blank");
        }
    }

    public static ReservationReference of(String value) {
        return new ReservationReference(value);
    }

    public static ReservationReference generate() {
        return new ReservationReference(UUID.randomUUID().toString().replace("-", "").substring(0, LENGTH));
    }
}
