package com.lbs.coupon.geo;

import com.lbs.coupon.model.entity.Store;

/**
 * Store matched against a consumer coordinate with exact Haversine distance in meters.
 */
public record GeoStoreMatch(Store store, double distanceMeters) {
}
