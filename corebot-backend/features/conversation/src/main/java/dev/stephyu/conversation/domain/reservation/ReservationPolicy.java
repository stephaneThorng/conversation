package dev.stephyu.conversation.domain.reservation;

import dev.stephyu.conversation.domain.availability.OpeningSlot;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.jspecify.annotations.NullMarked;

/**
 * Decides whether a reservation can be made and which tables to allocate.
 * Pure rule: it only reads the {@link CapacitySnapshot} it is given and the injected clock.
 */
@NullMarked
public final class ReservationPolicy {

    private static final int MAX_MERGED_TABLES = 3;

    private final Clock clock;

    public ReservationPolicy(Clock clock) {
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
    }

    public CapacityDecision evaluate(ReservationRequest request, CapacitySnapshot snapshot) {
        Objects.requireNonNull(request, "request must not be null");
        Objects.requireNonNull(snapshot, "snapshot must not be null");

        int peopleCount = request.peopleCount();
        ReservationConfig config = snapshot.config();
        if (config == null) {
            return new CapacityDecision.Rejected(
                    RejectionReason.RESERVATION_CONFIG_MISSING, peopleCount, 0, 0, false, List.of());
        }
        if (peopleCount < 1) {
            return rejected(RejectionReason.INVALID_PEOPLE_COUNT, request, config, 0,
                    List.of("Please request at least one guest."));
        }

        LocalDate date = request.date();
        LocalDate today = LocalDate.now(clock);
        if (date.isBefore(today)) {
            return rejected(RejectionReason.DATE_IN_PAST, request, config, 0,
                    List.of("Please choose a future date."));
        }
        if (date.isAfter(today.plusDays(config.maxAdvanceDays()))) {
            return rejected(RejectionReason.TOO_FAR_IN_ADVANCE, request, config, 0,
                    List.of("Please choose a closer date."));
        }
        if (snapshot.closure() != null) {
            return rejected(RejectionReason.CLOSED_EXCEPTION, request, config, 0,
                    List.of("The restaurant is closed on this date."));
        }

        List<OpeningSlot> daySlots = snapshot.daySlots();
        if (daySlots.isEmpty()) {
            return rejected(RejectionReason.CLOSED_DAY, request, config, 0,
                    List.of("The restaurant is closed on this day."));
        }

        LocalTime time = request.time();
        LocalDateTime start = LocalDateTime.of(date, time);
        LocalDateTime end = start.plusMinutes(config.reservationDurationMinutes());
        boolean withinHours = daySlots.stream().anyMatch(slot ->
                !time.isBefore(slot.openTime()) && !end.toLocalTime().isAfter(slot.closeTime()));
        if (!withinHours) {
            return rejected(RejectionReason.OUTSIDE_OPENING_HOURS, request, config, 0, formatSlots(daySlots));
        }

        List<Table> availableTables = availableTables(snapshot, start, end);
        List<Table> selectedTables = selectTables(availableTables, peopleCount, config.allowTableMerging());
        if (selectedTables.isEmpty()) {
            int availableSeats = availableTables.stream().mapToInt(Table::seatCount).sum();
            boolean fitsOnlyWithMerging = !config.allowTableMerging() && availableSeats >= peopleCount;
            List<String> alternatives = new ArrayList<>();
            alternatives.add("Try another time within the opening hours.");
            if (fitsOnlyWithMerging) {
                alternatives.add("This group fits only if table merging is enabled.");
            }
            return rejected(
                    fitsOnlyWithMerging ? RejectionReason.NEEDS_MERGING : RejectionReason.NO_CAPACITY,
                    request, config, availableSeats, alternatives);
        }

        return new CapacityDecision.Accepted(
                peopleCount,
                config.reservationDurationMinutes(),
                selectedTables.stream().mapToInt(Table::seatCount).sum(),
                config.allowTableMerging(),
                selectedTables);
    }

    private static CapacityDecision.Rejected rejected(
            RejectionReason reason,
            ReservationRequest request,
            ReservationConfig config,
            int availableSeats,
            List<String> suggestedAlternatives) {
        return new CapacityDecision.Rejected(
                reason,
                request.peopleCount(),
                config.reservationDurationMinutes(),
                availableSeats,
                config.allowTableMerging(),
                suggestedAlternatives);
    }

    private static List<String> formatSlots(List<OpeningSlot> daySlots) {
        return daySlots.stream()
                .map(slot -> slot.openTime() + "-" + slot.closeTime())
                .toList();
    }

    /** Active tables not held by an overlapping reservation, smallest first. */
    private static List<Table> availableTables(CapacitySnapshot snapshot, LocalDateTime start, LocalDateTime end) {
        Set<UUID> occupiedTableIds = new HashSet<>();
        for (ExistingReservation reservation : snapshot.reservations()) {
            if (!reservation.active() || !reservation.date().equals(start.toLocalDate())) {
                continue;
            }
            LocalDateTime existingStart = LocalDateTime.of(reservation.date(), reservation.time());
            LocalDateTime existingEnd = existingStart.plusMinutes(reservation.durationMinutes());
            if (existingStart.isBefore(end) && start.isBefore(existingEnd)) {
                occupiedTableIds.add(reservation.tableId());
            }
        }

        return snapshot.tables().stream()
                .filter(Table::active)
                .filter(table -> !occupiedTableIds.contains(table.tableId()))
                .sorted(Comparator.comparingInt(Table::seatCount).thenComparing(Table::tableNumber))
                .toList();
    }

    private static List<Table> selectTables(List<Table> availableTables, int peopleCount, boolean allowMerging) {
        if (availableTables.isEmpty()) {
            return List.of();
        }
        if (!allowMerging) {
            return availableTables.stream()
                    .filter(table -> table.seatCount() >= peopleCount)
                    .findFirst()
                    .map(List::of)
                    .orElse(List.of());
        }

        BestCombination bestCombination = new BestCombination();
        searchCombinations(availableTables, 0, new ArrayList<>(), 0, peopleCount, bestCombination);
        return bestCombination.tables().orElse(List.of());
    }

    private static void searchCombinations(
            List<Table> availableTables,
            int startIndex,
            List<Table> currentSelection,
            int currentSeats,
            int targetSeats,
            BestCombination bestCombination) {
        if (currentSeats >= targetSeats) {
            bestCombination.consider(currentSelection, currentSeats);
            return;
        }
        if (currentSelection.size() == MAX_MERGED_TABLES) {
            return;
        }

        for (int index = startIndex; index < availableTables.size(); index++) {
            Table candidate = availableTables.get(index);
            currentSelection.add(candidate);
            searchCombinations(
                    availableTables,
                    index + 1,
                    currentSelection,
                    currentSeats + candidate.seatCount(),
                    targetSeats,
                    bestCombination);
            currentSelection.remove(currentSelection.size() - 1);
        }
    }

    /** Keeps the combination with the fewest seats, then the fewest tables, then the lowest table numbers. */
    private static final class BestCombination {
        private List<Table> tables = List.of();
        private int totalSeats = Integer.MAX_VALUE;

        private void consider(List<Table> candidateTables, int seats) {
            List<Table> snapshot = List.copyOf(candidateTables);
            if (snapshot.isEmpty()) {
                return;
            }
            if (tables.isEmpty()
                    || seats < totalSeats
                    || (seats == totalSeats && compareTables(snapshot, tables) < 0)) {
                tables = snapshot;
                totalSeats = seats;
            }
        }

        private Optional<List<Table>> tables() {
            return tables.isEmpty() ? Optional.empty() : Optional.of(tables);
        }

        private static int compareTables(List<Table> left, List<Table> right) {
            int sizeComparison = Integer.compare(left.size(), right.size());
            if (sizeComparison != 0) {
                return sizeComparison;
            }
            List<String> leftNumbers = left.stream().map(Table::tableNumber).sorted().toList();
            List<String> rightNumbers = right.stream().map(Table::tableNumber).sorted().toList();
            for (int index = 0; index < Math.min(leftNumbers.size(), rightNumbers.size()); index++) {
                int comparison = leftNumbers.get(index).compareTo(rightNumbers.get(index));
                if (comparison != 0) {
                    return comparison;
                }
            }
            return Integer.compare(leftNumbers.size(), rightNumbers.size());
        }
    }
}
