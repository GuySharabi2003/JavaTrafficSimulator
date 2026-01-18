package gui;

import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.zip.GZIPInputStream;

import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamReader;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javafx.geometry.Point2D;
import javafx.geometry.Rectangle2D;
import javafx.scene.paint.Color;
import sim.RandomVehicles;
import sim.config.SimConfig;

/**
 * Parser for SUMO network and polygon files used by {@link SimulationPanel}.
 */
public class SimulationMapParser {
    private static final Logger log = LoggerFactory.getLogger(SimulationMapParser.class);

    private final int xmlBufferSize;
    private final double polyTileSize;

    public SimulationMapParser(int xmlBufferSize, double polyTileSize) {
        this.xmlBufferSize = xmlBufferSize;
        this.polyTileSize = polyTileSize;
    }

    /**
     * Parses the net file and polygon files in parallel and returns combined data.
     *
     * @param netFilePath path to net.xml
     * @param polyPaths   list of polygon file paths
     * @param config      simulation config for route preloading
     * @return parsed map data
     * @throws Exception if parsing fails
     */
    public ParsedMapData parseNetAndPolys(String netFilePath, List<String> polyPaths, SimConfig config)
            throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(3);
        try {
            java.util.concurrent.Callable<ParsedNetData> netTask = () -> {
                if (netFilePath == null || netFilePath.isEmpty())
                    return null;
                return parseNetFileStreaming(netFilePath);
            };
            Future<ParsedNetData> netFuture = pool.submit(netTask);

            java.util.concurrent.Callable<List<ParsedPolyData>> polyTask = () -> parsePolyFilesStreaming(polyPaths);
            Future<List<ParsedPolyData>> polyFuture = pool.submit(polyTask);

            java.util.concurrent.Callable<Void> routeTask = () -> {
                if (config != null) {
                    RandomVehicles.preloadRouteData(config);
                }
                return null;
            };
            Future<Void> routeFuture = pool.submit(routeTask);

            ParsedNetData netData = netFuture.get();
            List<ParsedPolyData> polys = polyFuture.get();
            routeFuture.get();
            return new ParsedMapData(netData, polys);
        } finally {
            pool.shutdown();
        }
    }

    /**
     * Streams and parses the net.xml file to extract lane polylines and bounds.
     *
     * @param netFilePath path to net.xml
     * @return parsed net data
     * @throws Exception if parsing fails
     */
    public ParsedNetData parseNetFileStreaming(String netFilePath) throws Exception {
        if (netFilePath == null || netFilePath.isEmpty())
            return null;

        List<List<Point2D>> parsedNetPolylines = new ArrayList<>();
        List<LaneShape> parsedLaneShapes = new ArrayList<>();
        List<Rectangle2D> parsedLaneBounds = new ArrayList<>();
        Map<String, List<LaneShape>> parsedStreetNameToLanes = new HashMap<>();
        Map<String, String> edgeIdToStreetName = new HashMap<>();

        double parsedMinX = Double.POSITIVE_INFINITY;
        double parsedMinY = Double.POSITIVE_INFINITY;
        double parsedMaxX = Double.NEGATIVE_INFINITY;
        double parsedMaxY = Double.NEGATIVE_INFINITY;

        XMLInputFactory factory = newXmlInputFactory();
        try (InputStream in = new BufferedInputStream(new FileInputStream(netFilePath), xmlBufferSize)) {
            XMLStreamReader reader = factory.createXMLStreamReader(in);
            try {
                while (reader.hasNext()) {
                    int event = reader.next();
                    if (event == XMLStreamConstants.START_ELEMENT) {
                        String name = reader.getLocalName();
                        if ("edge".equals(name)) {
                            String edgeId = reader.getAttributeValue(null, "id");
                            if (edgeId != null && !edgeId.isEmpty() && !edgeId.startsWith(":")) {
                                String streetName = reader.getAttributeValue(null, "name");
                                if (streetName != null && !streetName.isEmpty()) {
                                    edgeIdToStreetName.put(edgeId, streetName);
                                }
                            }
                        } else if ("lane".equals(name)) {
                            String laneId = reader.getAttributeValue(null, "id");
                            String laneShape = reader.getAttributeValue(null, "shape");
                            if (laneId == null || laneId.isEmpty() || laneShape == null || laneShape.isEmpty()) {
                                continue;
                            }
                            ShapeParseResult shape = parseShape(laneShape);
                            if (shape.n < 2)
                                continue;

                            List<Point2D> poly = new ArrayList<>(shape.n);
                            for (int i = 0; i < shape.n; i++) {
                                poly.add(new Point2D(shape.xs[i], shape.ys[i]));
                            }

                            parsedNetPolylines.add(poly);
                            parsedLaneShapes.add(new LaneShape(laneId, poly));
                            if (shape.minX != Double.POSITIVE_INFINITY && shape.minY != Double.POSITIVE_INFINITY
                                    && shape.maxX != Double.NEGATIVE_INFINITY
                                    && shape.maxY != Double.NEGATIVE_INFINITY) {
                                parsedLaneBounds.add(new Rectangle2D(shape.minX, shape.minY,
                                        Math.max(0, shape.maxX - shape.minX), Math.max(0, shape.maxY - shape.minY)));
                            } else {
                                parsedLaneBounds.add(new Rectangle2D(0, 0, 0, 0));
                            }

                            if (shape.minX < parsedMinX)
                                parsedMinX = shape.minX;
                            if (shape.minY < parsedMinY)
                                parsedMinY = shape.minY;
                            if (shape.maxX > parsedMaxX)
                                parsedMaxX = shape.maxX;
                            if (shape.maxY > parsedMaxY)
                                parsedMaxY = shape.maxY;

                            String edgeId = laneId;
                            int underscoreIdx = laneId.indexOf('_');
                            if (underscoreIdx > 0) {
                                edgeId = laneId.substring(0, underscoreIdx);
                            }
                            String streetName = edgeIdToStreetName.get(edgeId);
                            if (streetName != null && !streetName.isEmpty()) {
                                parsedStreetNameToLanes.computeIfAbsent(streetName, k -> new ArrayList<>())
                                        .add(new LaneShape(laneId, poly));
                            }
                        }
                    }
                }
            } finally {
                try {
                    reader.close();
                } catch (Exception e) {
                    log.debug("Failed to close XMLStreamReader for net.xml", e);
                }
            }
        }

        log.debug("Bounding box after net parsing: minX={}, maxX={}, minY={}, maxY={}",
                parsedMinX, parsedMaxX, parsedMinY, parsedMaxY);
        if (parsedMinX == Double.POSITIVE_INFINITY || parsedMaxX == Double.NEGATIVE_INFINITY
                || parsedMinY == Double.POSITIVE_INFINITY || parsedMaxY == Double.NEGATIVE_INFINITY) {
            log.error("Net parsing produced invalid bounding box; no valid coordinates found.");
        }
        if (parsedMinX == parsedMaxX || parsedMinY == parsedMaxY) {
            log.warn("Net parsing bounding box has no extent (min==max)");
        }

        return new ParsedNetData(parsedNetPolylines, parsedLaneShapes, parsedLaneBounds,
                parsedStreetNameToLanes, parsedMinX, parsedMinY, parsedMaxX, parsedMaxY);
    }

    /**
     * Parses multiple polygon files in parallel.
     *
     * @param polyPaths list of polygon file paths
     * @return parsed polygon data list
     * @throws Exception if parsing fails
     */
    public List<ParsedPolyData> parsePolyFilesStreaming(List<String> polyPaths) throws Exception {
        List<ParsedPolyData> polys = new ArrayList<>();
        if (polyPaths == null)
            return polys;
        List<String> validPaths = new ArrayList<>();
        for (String polyPath : polyPaths) {
            if (polyPath == null || polyPath.isEmpty())
                continue;
            File polyFile = new File(polyPath);
            if (!polyFile.exists())
                continue;
            validPaths.add(polyPath);
        }
        if (validPaths.isEmpty())
            return polys;

        ExecutorService pool = Executors.newFixedThreadPool(validPaths.size());
        try {
            List<Future<ParsedPolyData>> futures = new ArrayList<>();
            for (String polyPath : validPaths) {
                futures.add(pool.submit(() -> parsePolyFileStreaming(polyPath)));
            }
            for (Future<ParsedPolyData> future : futures) {
                ParsedPolyData data = future.get();
                if (data != null)
                    polys.add(data);
            }
        } finally {
            pool.shutdown();
        }
        return polys;
    }

    /**
     * Streams and parses a polygon file.
     *
     * @param polyFilePath path to polygon file
     * @return parsed polygon data
     * @throws Exception if parsing fails
     */
    public ParsedPolyData parsePolyFileStreaming(String polyFilePath) throws Exception {
        if (polyFilePath == null || polyFilePath.isEmpty())
            return null;

        List<PolyShape> parsedPolys = new ArrayList<>();
        Map<Long, List<PolyShape>> parsedIndex = new HashMap<>();

        XMLInputFactory factory = newXmlInputFactory();
        try (InputStream in = openBufferedStream(new File(polyFilePath))) {
            XMLStreamReader reader = factory.createXMLStreamReader(in);
            try {
                while (reader.hasNext()) {
                    int event = reader.next();
                    if (event == XMLStreamConstants.START_ELEMENT && "poly".equals(reader.getLocalName())) {
                        String shape = reader.getAttributeValue(null, "shape");
                        if (shape == null || shape.isEmpty())
                            continue;

                        ShapeParseResult parsed = parseShape(shape);
                        if (parsed.n < 2)
                            continue;

                        String colorAttr = reader.getAttributeValue(null, "color");
                        Color baseColor = parsePolyColor(colorAttr);
                        String fillAttr = reader.getAttributeValue(null, "fill");
                        boolean fill = fillAttr == null || !"0".equals(fillAttr);
                        double layer = 0.0;
                        try {
                            String layerAttr = reader.getAttributeValue(null, "layer");
                            if (layerAttr != null && !layerAttr.isEmpty()) {
                                layer = Double.parseDouble(layerAttr);
                            }
                        } catch (Exception e) {
                            log.debug("Failed to parse polygon layer attribute", e);
                        }

                        Rectangle2D bounds = new Rectangle2D(parsed.minX, parsed.minY,
                                Math.max(0, parsed.maxX - parsed.minX), Math.max(0, parsed.maxY - parsed.minY));
                        PolyShape poly = new PolyShape(parsed.xs, parsed.ys, parsed.n, baseColor, fill, bounds, layer);
                        parsedPolys.add(poly);
                        indexPolyShape(poly, parsedIndex);
                    }
                }
            } finally {
                try {
                    reader.close();
                } catch (Exception e) {
                    log.debug("Failed to close XMLStreamReader for polygon file", e);
                }
            }
        }

        return new ParsedPolyData(parsedPolys, parsedIndex);
    }

    /**
     * Opens a buffered (and optionally gzipped) input stream for the given file.
     *
     * @param file input file
     * @return input stream
     * @throws Exception if file cannot be opened
     */
    private InputStream openBufferedStream(File file) throws Exception {
        InputStream in = new BufferedInputStream(new FileInputStream(file), xmlBufferSize);
        if (file.getName().endsWith(".gz")) {
            return new GZIPInputStream(in, xmlBufferSize);
        }
        return in;
    }

    /**
     * Creates an XMLInputFactory, preferring Woodstox when available.
     *
     * @return XMLInputFactory instance
     */
    private XMLInputFactory newXmlInputFactory() {
        try {
            return (XMLInputFactory) Class.forName("com.ctc.wstx.stax.WstxInputFactory")
                    .getDeclaredConstructor().newInstance();
        } catch (Throwable t) {
            log.debug("Woodstox not available, falling back to default XMLInputFactory", t);
            try {
                System.setProperty("javax.xml.stream.XMLInputFactory",
                        "com.ctc.wstx.stax.WstxInputFactory");
                return XMLInputFactory.newInstance();
            } catch (Throwable fallback) {
                log.error("Failed to create XMLInputFactory", fallback);
                throw new RuntimeException(
                        "No StAX XMLInputFactory available. Ensure woodstox-core is on the classpath.", fallback);
            }
        }
    }

    /**
     * Parses a SUMO shape string into coordinate arrays and bounds.
     *
     * @param shape shape attribute string
     * @return parsed shape result
     */
    private ShapeParseResult parseShape(String shape) {
        int len = shape.length();
        int i = 0;
        double[] xs = new double[64];
        double[] ys = new double[64];
        int n = 0;
        double minX = Double.POSITIVE_INFINITY;
        double minY = Double.POSITIVE_INFINITY;
        double maxX = Double.NEGATIVE_INFINITY;
        double maxY = Double.NEGATIVE_INFINITY;

        while (i < len) {
            while (i < len && shape.charAt(i) == ' ')
                i++;
            if (i >= len)
                break;
            int start = i;
            while (i < len && shape.charAt(i) != ',' && shape.charAt(i) != ' ')
                i++;
            if (i >= len)
                break;
            double x = parseDoubleFast(shape, start, i);
            if (i < len && shape.charAt(i) == ',')
                i++;
            start = i;
            while (i < len && shape.charAt(i) != ' ')
                i++;
            if (start == i)
                break;
            double y = parseDoubleFast(shape, start, i);

            if (n == xs.length) {
                xs = java.util.Arrays.copyOf(xs, xs.length * 2);
                ys = java.util.Arrays.copyOf(ys, ys.length * 2);
            }
            xs[n] = x;
            ys[n] = y;
            n++;

            if (x < minX)
                minX = x;
            if (y < minY)
                minY = y;
            if (x > maxX)
                maxX = x;
            if (y > maxY)
                maxY = y;
        }

        if (n < xs.length) {
            xs = java.util.Arrays.copyOf(xs, n);
            ys = java.util.Arrays.copyOf(ys, n);
        }
        return new ShapeParseResult(xs, ys, n, minX, minY, maxX, maxY);
    }

    /**
     * Parses a substring as a double without allocations.
     *
     * @param s     input string
     * @param start start index
     * @param end   end index
     * @return parsed double
     */
    private double parseDoubleFast(String s, int start, int end) {
        if (start >= end)
            return 0.0;
        int i = start;
        boolean negative = false;
        if (s.charAt(i) == '-') {
            negative = true;
            i++;
        }
        long intPart = 0L;
        while (i < end) {
            char c = s.charAt(i);
            if (c < '0' || c > '9')
                break;
            intPart = intPart * 10L + (c - '0');
            i++;
        }
        double value = intPart;
        if (i < end && s.charAt(i) == '.') {
            i++;
            double frac = 0.0;
            double div = 1.0;
            while (i < end) {
                char c = s.charAt(i);
                if (c < '0' || c > '9')
                    break;
                frac = frac * 10.0 + (c - '0');
                div *= 10.0;
                i++;
            }
            value += frac / div;
        }
        return negative ? -value : value;
    }

    /**
     * Parses a polygon color attribute to a JavaFX color.
     *
     * @param colorAttr color attribute string
     * @return parsed color or fallback
     */
    private Color parsePolyColor(String colorAttr) {
        if (colorAttr == null || colorAttr.isEmpty())
            return Color.web("#d7d7d7");
        String c = colorAttr.trim().toLowerCase();
        if ("white".equals(c))
            return Color.WHITE;
        if ("black".equals(c))
            return Color.BLACK;
        if (c.contains(",")) {
            String[] parts = c.split(",");
            try {
                int r = Integer.parseInt(parts[0].trim());
                int g = Integer.parseInt(parts[1].trim());
                int b = Integer.parseInt(parts[2].trim());
                return Color.rgb(r, g, b);
            } catch (Exception e) {
                log.debug("Failed to parse polygon RGB color: {}", colorAttr, e);
            }
        }
        try {
            return Color.web(c);
        } catch (Exception e) {
            log.debug("Failed to parse polygon color: {}", colorAttr, e);
        }
        return Color.web("#d7d7d7");
    }

    /**
     * Inserts a polygon shape into the tile index for fast spatial lookup.
     *
     * @param poly  polygon shape
     * @param index tile index map
     */
    private void indexPolyShape(PolyShape poly, Map<Long, List<PolyShape>> index) {
        Rectangle2D b = poly.bounds;
        int minTx = worldToTile(b.getMinX());
        int maxTx = worldToTile(b.getMaxX());
        int minTy = worldToTile(b.getMinY());
        int maxTy = worldToTile(b.getMaxY());
        for (int tx = minTx; tx <= maxTx; tx++) {
            for (int ty = minTy; ty <= maxTy; ty++) {
                long key = tileKey(tx, ty);
                index.computeIfAbsent(key, k -> new ArrayList<>()).add(poly);
            }
        }
    }

    /**
     * Converts a world coordinate to a tile index.
     *
     * @param v world coordinate
     * @return tile index
     */
    private int worldToTile(double v) {
        return (int) Math.floor(v / polyTileSize);
    }

    /**
     * Builds a hashable tile key from tile coordinates.
     *
     * @param tx tile x index
     * @param ty tile y index
     * @return packed tile key
     */
    private long tileKey(int tx, int ty) {
        return (((long) tx) << 32) ^ (ty & 0xffffffffL);
    }

    public record ParsedNetData(List<List<Point2D>> netPolylines,
            List<LaneShape> laneShapes,
            List<Rectangle2D> laneBoundsWorld,
            Map<String, List<LaneShape>> streetNameToLanes,
            double netMinX,
            double netMinY,
            double netMaxX,
            double netMaxY) {
    }

    public record ParsedPolyData(List<PolyShape> polyShapes,
            Map<Long, List<PolyShape>> polyTileIndex) {
    }

    public record ParsedMapData(ParsedNetData netData,
            List<ParsedPolyData> polyData) {
    }

    public static class LaneShape {
        public final String laneId;
        public final List<Point2D> poly;

        public LaneShape(String laneId, List<Point2D> poly) {
            this.laneId = laneId;
            this.poly = poly;
        }
    }

    public static class PolyShape {
        public final double[] xs;
        public final double[] ys;
        public final int n;
        public final Color color;
        public final boolean fill;
        public final Rectangle2D bounds;
        public final double layer;
        public int drawToken = 0;

        public PolyShape(double[] xs, double[] ys, int n, Color color, boolean fill, Rectangle2D bounds, double layer) {
            this.xs = xs;
            this.ys = ys;
            this.n = n;
            this.color = color;
            this.fill = fill;
            this.bounds = bounds;
            this.layer = layer;
        }
    }

    private static class ShapeParseResult {
        final double[] xs;
        final double[] ys;
        final int n;
        final double minX;
        final double minY;
        final double maxX;
        final double maxY;

        ShapeParseResult(double[] xs, double[] ys, int n, double minX, double minY, double maxX, double maxY) {
            this.xs = xs;
            this.ys = ys;
            this.n = n;
            this.minX = minX;
            this.minY = minY;
            this.maxX = maxX;
            this.maxY = maxY;
        }
    }
}
