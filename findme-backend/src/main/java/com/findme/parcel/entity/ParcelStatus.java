package com.findme.parcel.entity;

/**
 * Parcel status state machine:
 * BOOKED → PICKED_UP → IN_TRANSIT → ARRIVED_HUB → ARRIVED_BRANCH → OUT_FOR_DELIVERY → DELIVERED
 *                                                                                    → RETURNED
 *                                                                   → CANCELLED
 */
public enum ParcelStatus {
    BOOKED,
    PICKED_UP,
    IN_TRANSIT,
    ARRIVED_HUB,
    ARRIVED_BRANCH,
    OUT_FOR_DELIVERY,
    DELIVERED,
    RETURNED,
    CANCELLED
}
