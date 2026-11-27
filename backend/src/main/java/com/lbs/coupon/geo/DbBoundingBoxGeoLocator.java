package com.lbs.coupon.geo;

import com.lbs.coupon.mapper.StoreMapper;
import com.lbs.coupon.model.entity.Store;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;

/**
 * Relational DB two-phase LBS store locator (Bounding Box SQL pre-filter + Haversine filter).
 * Serves as default locator in local SQLite mode and automatic fallback if Redis is unavailable.
 */
@Component("dbBoundingBoxGeoLocator")
@RequiredArgsConstructor
public class DbBoundingBoxGeoLocator implements StoreGeoLocator {

    private final StoreMapper storeMapper;

    @Override
    public List<GeoStoreMatch> findNearbyActiveStores(double lat, double lng, double radiusKm) {
        BoundingBox box = GeoUtils.computeBoundingBox(lat, lng, radiusKm);
        double maxMeters = radiusKm * 1000.0;
        List<Store> candidates = storeMapper.findActiveInBoundingBox(
                box.minLat(), box.maxLat(), box.minLng(), box.maxLng());

        return candidates.stream()
                .map(store -> new GeoStoreMatch(
                        store,
                        GeoUtils.haversineDistanceMeters(lat, lng, store.getLat(), store.getLng())))
                .filter(match -> match.distanceMeters() <= maxMeters)
                .sorted(Comparator.comparingDouble(GeoStoreMatch::distanceMeters)
                        .thenComparing(m -> m.store().getId()))
                .toList();
    }
}
