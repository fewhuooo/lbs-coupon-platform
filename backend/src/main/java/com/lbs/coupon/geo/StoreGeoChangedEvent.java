package com.lbs.coupon.geo;

/**
 * Domain event published when a store is created, updated, toggled, or deleted.
 */
public record StoreGeoChangedEvent(Long storeId, boolean deleted) {
}
