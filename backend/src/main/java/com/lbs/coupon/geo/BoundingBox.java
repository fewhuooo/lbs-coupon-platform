package com.lbs.coupon.geo;

/**
 * Axis-aligned latitude/longitude bounding box for coarse spatial index pre-filtering.
 */
public record BoundingBox(double minLat, double maxLat, double minLng, double maxLng) {
}
