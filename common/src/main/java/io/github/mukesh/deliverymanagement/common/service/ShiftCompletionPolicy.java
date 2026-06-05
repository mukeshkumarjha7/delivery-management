package io.github.mukesh.deliverymanagement.common.service;

/**
 * Extension point for validating and cleaning up resources before a shift completes.
 * Implementations in other modules are auto-discovered by Spring and called by ShiftService.
 */
public interface ShiftCompletionPolicy {
    void validate(Long shiftId);
}
