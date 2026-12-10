package dev.stephyu.conversation.domain.availability;

import java.util.List;
import org.jspecify.annotations.NullMarked;

@NullMarked
public record WeeklyOpeningHours(int dayOfWeek, String dayName, List<OpeningSlot> slots) {

    public WeeklyOpeningHours {
        slots = List.copyOf(slots);
    }
}
