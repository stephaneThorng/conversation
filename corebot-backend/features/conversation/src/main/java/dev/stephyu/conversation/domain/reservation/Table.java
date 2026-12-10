package dev.stephyu.conversation.domain.reservation;

import java.util.UUID;
import org.jspecify.annotations.NullMarked;

@NullMarked
public record Table(UUID tableId, String tableNumber, int seatCount, boolean active) {
}
