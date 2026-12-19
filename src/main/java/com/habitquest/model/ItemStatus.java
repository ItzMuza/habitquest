package com.habitquest.model;

/**
 * AVAILABLE = in the inventory, ARMED = a Sword that is ready for the next habit,
 * IN_BET = locked in an active duel, USED = consumed.
 */
public enum ItemStatus {
    AVAILABLE, ARMED, IN_BET, USED
}
