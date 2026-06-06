package io.github.mukesh.deliverymanagement.shift.dto;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;

/**
 * Request body for bulk-populating monthly shifts.
 *
 * offDays:        any 2 days of the week the driver does not work (e.g. THURSDAY, FRIDAY).
 *                 Defaults to THURSDAY + FRIDAY if omitted.
 * startTime / endTime: base shift window. Defaults to 08:00–16:00 if omitted.
 * constantShift:  when true, every working day in the month gets the same shift time.
 *                 When false (default), the shift window shifts forward by 2 hours each week
 *                 (week 1 = base, week 2 = base+2h, week 3 = base+4h, …).
 */
public record ShiftPopulateRequest(
        Long driverId,
        int year,
        int month,
        List<DayOfWeek> offDays,
        LocalTime startTime,
        LocalTime endTime,
        Boolean constantShift
) {
    private static final List<DayOfWeek> DEFAULT_OFF_DAYS =
            List.of(DayOfWeek.THURSDAY, DayOfWeek.FRIDAY);
    private static final LocalTime DEFAULT_START = LocalTime.of(8, 0);
    private static final LocalTime DEFAULT_END   = LocalTime.of(16, 0);

    public List<DayOfWeek> resolvedOffDays() {
        return (offDays != null && !offDays.isEmpty()) ? offDays : DEFAULT_OFF_DAYS;
    }

    public LocalTime resolvedStartTime() {
        return startTime != null ? startTime : DEFAULT_START;
    }

    public LocalTime resolvedEndTime() {
        return endTime != null ? endTime : DEFAULT_END;
    }

    /** Returns true only when the caller explicitly passed constantShift=true. */
    public boolean isConstantShift() {
        return Boolean.TRUE.equals(constantShift);
    }
}
