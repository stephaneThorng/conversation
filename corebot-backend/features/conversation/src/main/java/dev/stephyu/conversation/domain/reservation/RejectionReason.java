package dev.stephyu.conversation.domain.reservation;

import org.jspecify.annotations.NullMarked;

/** Why a reservation cannot be made. {@link #code()} is the stable value exposed to the LLM. */
@NullMarked
public enum RejectionReason {
    RESERVATION_CONFIG_MISSING("reservation_config_missing"),
    INVALID_PEOPLE_COUNT("invalid_people_count"),
    DATE_IN_PAST("date_in_past"),
    TOO_FAR_IN_ADVANCE("too_far_in_advance"),
    CLOSED_EXCEPTION("closed_exception"),
    CLOSED_DAY("closed_day"),
    OUTSIDE_OPENING_HOURS("outside_opening_hours"),
    NEEDS_MERGING("needs_merging"),
    NO_CAPACITY("no_capacity");

    private final String code;

    RejectionReason(String code) {
        this.code = code;
    }

    public String code() {
        return code;
    }
}
