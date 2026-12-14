package me.niteshh.locationtracker.shared.geo;

import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.Point;
import org.locationtech.jts.geom.PrecisionModel;

/**
 * Builds PostGIS/JTS {@link Point}s (SRID 4326, WGS84) from plain lat/lng --
 * the single place that touches the geometry library, so the rest of the
 * domain model stays free of PostGIS/JTS imports (Section 5.1).
 */
public final class GeoUtil {

    public static final int WGS84_SRID = 4326;
    private static final GeometryFactory FACTORY = new GeometryFactory(new PrecisionModel(), WGS84_SRID);

    private GeoUtil() {
    }

    /** JTS/PostGIS point order is (x=longitude, y=latitude). */
    public static Point point(double latitude, double longitude) {
        Point point = FACTORY.createPoint(new Coordinate(longitude, latitude));
        point.setSRID(WGS84_SRID);
        return point;
    }
}
