package dev.stephyu.conversation.domain.availability;

import java.util.List;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public record AvailabilitySnapshot(
        String establishmentId,
        List<WeeklyOpeningHours> weeklyOpeningHours,
        List<Closure> upcomingClosures,
        @Nullable RequestedAvailability requestedAvailability) {

    public AvailabilitySnapshot {
        weeklyOpeningHours = List.copyOf(weeklyOpeningHours);
        upcomingClosures = List.copyOf(upcomingClosures);
    }
}
