package com.lbs.coupon.geo;

/**
 * Spatial calculation utilities for Bounding Box pre-filtering and Haversine spherical distance.
 */
public final class GeoUtils {

    public static final double EARTH_RADIUS_METERS = 6_371_000.0;

    private GeoUtils() {
    }

    /**
     * Calculates great-circle distance in meters between two WGS84 coordinates using Haversine formula.
     */
    public static double haversineDistanceMeters(double lat1, double lng1, double lat2, double lng2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double radLat1 = Math.toRadians(lat1);
        double radLat2 = Math.toRadians(lat2);

        double sinHalfDLat = Math.sin(dLat / 2.0);
        double sinHalfDLng = Math.sin(dLng / 2.0);
        double a = sinHalfDLat * sinHalfDLat
                + Math.cos(radLat1) * Math.cos(radLat2) * sinHalfDLng * sinHalfDLng;
        double c = 2.0 * Math.atan2(Math.sqrt(a), Math.sqrt(Math.max(0.0, 1.0 - a)));
        double meters = EARTH_RADIUS_METERS * c;
        return Math.round(meters * 10.0) / 10.0;
    }

    /**
     * Computes a bounding box enclosing a circle of radiusKm centered at (lat, lng).
     */
    public static BoundingBox computeBoundingBox(double lat, double lng, double radiusKm) {
        if (radiusKm <= 0) {
            throw new IllegalArgumentException("radiusKm must be positive");
        }
        double radiusMeters = radiusKm * 1000.0;
        double deltaLat = Math.toDegrees(radiusMeters / EARTH_RADIUS_METERS);
        double cosLat = Math.max(Math.cos(Math.toRadians(lat)), 1e-6);
        double deltaLng = Math.toDegrees(radiusMeters / (EARTH_RADIUS_METERS * cosLat));

        double minLat = Math.max(-90.0, lat - deltaLat);
        double maxLat = Math.min(90.0, lat + deltaLat);
        double minLng = Math.max(-180.0, lng - deltaLng);
        double maxLng = Math.min(180.0, lng + deltaLng);
        return new BoundingBox(minLat, maxLat, minLng, maxLng);
    }
}
