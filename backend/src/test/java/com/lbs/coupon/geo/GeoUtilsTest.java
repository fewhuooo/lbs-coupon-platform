package com.lbs.coupon.geo;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

class GeoUtilsTest {

    @Test
    void testHaversineDistancePrecisionBetweenTianheSportsCenterAndK11Store() {
        double distMeters = GeoUtils.haversineDistanceMeters(23.1320, 113.3245, 23.1185, 113.3266);
        assertTrue(distMeters > 1480.0 && distMeters < 1560.0,
                "Expected distance around ~1516m, got " + distMeters);
    }

    @Test
    void testFiveKilometerBoundaryPrecision() {
        double baseLat = 23.1320;
        double baseLng = 113.3245;

        double insideLat = 23.1767862; // ~4980m north
        double outsideLat = 23.1771459; // ~5020m north

        double insideMeters = GeoUtils.haversineDistanceMeters(baseLat, baseLng, insideLat, baseLng);
        double outsideMeters = GeoUtils.haversineDistanceMeters(baseLat, baseLng, outsideLat, baseLng);

        assertTrue(insideMeters <= 5000.0 && insideMeters > 4950.0,
                "Expected ~4980m inside 5km, got " + insideMeters);
        assertTrue(outsideMeters > 5000.0 && outsideMeters < 5050.0,
                "Expected ~5020m outside 5km, got " + outsideMeters);
    }

    @Test
    void testBoundingBoxContainsFiveKilometerPoints() {
        double lat = 23.1320;
        double lng = 113.3245;
        BoundingBox box = GeoUtils.computeBoundingBox(lat, lng, 5.0);

        double metersPerDegLat = (2.0 * Math.PI * GeoUtils.EARTH_RADIUS_METERS) / 360.0;
        double metersPerDegLng = metersPerDegLat * Math.cos(Math.toRadians(lat));

        double dLat5Km = 5000.0 / metersPerDegLat;
        double dLng5Km = 5000.0 / metersPerDegLng;

        assertTrue(box.minLat() <= lat - dLat5Km + 1e-6);
        assertTrue(box.maxLat() >= lat + dLat5Km - 1e-6);
        assertTrue(box.minLng() <= lng - dLng5Km + 1e-6);
        assertTrue(box.maxLng() >= lng + dLng5Km - 1e-6);
    }
}
