package com.lbs.coupon.geo;

import java.util.List;

/**
 * Abstraction for nearby active store lookup.
 * Local SQLite uses Bounding Box + Haversine; production deployments can swap in a Redis GEO implementation.
 */
public interface StoreGeoLocator {

    List<GeoStoreMatch> findNearbyActiveStores(double lat, double lng, double radiusKm);
}
