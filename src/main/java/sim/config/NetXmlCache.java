package sim.config;

import java.io.BufferedInputStream;
import java.io.FileInputStream;
import java.io.InputStream;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamReader;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Shared cache for parsed SUMO net.xml documents to avoid repeated parsing.
 */
public final class NetXmlCache {
    private static final Logger log = LoggerFactory.getLogger(NetXmlCache.class);
    private static final int XML_BUFFER_SIZE = 1024 * 1024;
    private static final Map<String, NetSummary> NET_SUMMARY_CACHE = new HashMap<>();

    private NetXmlCache() {
    }

    /**
     * Creates an XMLInputFactory, preferring Woodstox when available.
     *
     * @return configured XMLInputFactory
     */
    private static XMLInputFactory newXmlInputFactory() {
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

    private static class NetSummary {
        final Map<String, String> edgeNames;
        final Set<String> edgeIds;
        final Map<String, Set<String>> edgePermissions;

        NetSummary(Map<String, String> edgeNames, Set<String> edgeIds, Map<String, Set<String>> edgePermissions) {
            this.edgeNames = edgeNames;
            this.edgeIds = edgeIds;
            this.edgePermissions = edgePermissions;
        }
    }

    /**
     * Resolves the net.xml path referenced by the given sumocfg file.
     *
     * @param cfg simulation configuration
     * @return absolute/relative net.xml path or null if missing
     * @throws Exception if parsing fails
     */
    public static String resolveNetPathFromConfig(SimConfig cfg) throws Exception {
        if (cfg == null)
            return null;
        String cfgPath = cfg.getSumoConfigFile();
        if (cfgPath == null || cfgPath.isEmpty())
            return null;
        java.io.File cfgFile = new java.io.File(cfgPath);
        String baseDir = (cfgFile.getParent() != null) ? cfgFile.getParent() : ".";

        XMLInputFactory factory = newXmlInputFactory();
        try (InputStream in = new BufferedInputStream(new FileInputStream(cfgPath), XML_BUFFER_SIZE)) {
            XMLStreamReader reader = factory.createXMLStreamReader(in);
            try {
                while (reader.hasNext()) {
                    int event = reader.next();
                    if (event == XMLStreamConstants.START_ELEMENT && "net-file".equals(reader.getLocalName())) {
                        String netFileName = reader.getAttributeValue(null, "value");
                        if (netFileName != null && !netFileName.isEmpty()) {
                            return baseDir + java.io.File.separator + netFileName;
                        }
                    }
                }
            } finally {
                try {
                    reader.close();
                } catch (Exception e) {
                    log.debug("Failed to close XMLStreamReader", e);
                }
            }
        }
        return null;
    }

    /**
     * Returns edge names parsed from the given net.xml path.
     *
     * @param netPath net.xml path
     * @return map of edge ID to display name
     * @throws Exception if parsing fails
     */
    public static synchronized Map<String, String> getEdgeNames(String netPath) throws Exception {
        NetSummary summary = getOrParseSummary(netPath, null);
        return summary != null ? summary.edgeNames : Collections.emptyMap();
    }

    /**
     * Returns all edge IDs parsed from the given net.xml path.
     *
     * @param netPath net.xml path
     * @return set of edge IDs
     * @throws Exception if parsing fails
     */
    public static synchronized Set<String> getEdgeIds(String netPath) throws Exception {
        NetSummary summary = getOrParseSummary(netPath, null);
        return summary != null ? summary.edgeIds : Collections.emptySet();
    }

    /**
     * Returns edge-to-allowed-classes mapping for a given net.xml.
     *
     * @param netPath          net.xml path
     * @param permittedClasses set of allowed classes to consider
     * @return map of edge ID to permitted classes
     * @throws Exception if parsing fails
     */
    public static synchronized Map<String, Set<String>> getEdgePermissions(String netPath, Set<String> permittedClasses)
            throws Exception {
        NetSummary summary = getOrParseSummary(netPath, permittedClasses);
        return summary != null ? summary.edgePermissions : Collections.emptyMap();
    }

    /**
     * Convenience helper to load edge names for a given configuration.
     *
     * @param cfg simulation configuration
     * @return map of edge ID to display name
     * @throws Exception if parsing fails
     */
    public static Map<String, String> getEdgeNamesForConfig(SimConfig cfg) throws Exception {
        String netPath = resolveNetPathFromConfig(cfg);
        return netPath != null ? getEdgeNames(netPath) : Collections.emptyMap();
    }

    /**
     * Convenience helper to load edge IDs for a given configuration.
     *
     * @param cfg simulation configuration
     * @return set of edge IDs
     * @throws Exception if parsing fails
     */
    public static Set<String> getEdgeIdsForConfig(SimConfig cfg) throws Exception {
        String netPath = resolveNetPathFromConfig(cfg);
        return netPath != null ? getEdgeIds(netPath) : Collections.emptySet();
    }

    /**
     * Convenience helper to load edge permissions for a given configuration.
     *
     * @param cfg              simulation configuration
     * @param permittedClasses set of allowed classes to consider
     * @return map of edge ID to permitted classes
     * @throws Exception if parsing fails
     */
    public static Map<String, Set<String>> getEdgePermissionsForConfig(SimConfig cfg, Set<String> permittedClasses)
            throws Exception {
        String netPath = resolveNetPathFromConfig(cfg);
        return netPath != null ? getEdgePermissions(netPath, permittedClasses) : Collections.emptyMap();
    }

    /**
     * Returns a cached net summary or parses it if missing.
     *
     * @param netPath          net.xml path
     * @param permittedClasses set of allowed classes to consider
     * @return cached or parsed summary
     * @throws Exception if parsing fails
     */
    private static NetSummary getOrParseSummary(String netPath, Set<String> permittedClasses) throws Exception {
        if (netPath == null || netPath.isEmpty())
            return null;
        NetSummary cached = NET_SUMMARY_CACHE.get(netPath);
        if (cached != null)
            return cached;
        NetSummary parsed = parseNetSummary(netPath, permittedClasses);
        if (parsed != null) {
            NET_SUMMARY_CACHE.put(netPath, parsed);
        }
        return parsed;
    }

    /**
     * Parses net.xml into a summary of edge names, IDs, and permissions.
     *
     * @param netPath          net.xml path
     * @param permittedClasses set of allowed classes to consider
     * @return parsed summary
     * @throws Exception if parsing fails
     */
    private static NetSummary parseNetSummary(String netPath, Set<String> permittedClasses) throws Exception {
        Map<String, String> edgeNames = new HashMap<>();
        Set<String> edgeIds = new HashSet<>();
        Map<String, Set<String>> edgePermissions = new HashMap<>();

        XMLInputFactory factory = newXmlInputFactory();
        try (InputStream in = new BufferedInputStream(new FileInputStream(netPath), XML_BUFFER_SIZE)) {
            XMLStreamReader reader = factory.createXMLStreamReader(in);
            String currentEdgeId = null;
            String currentFunc = null;
            Set<String> currentAllowed = null;
            boolean currentHasExplicit = false;
            try {
                while (reader.hasNext()) {
                    int event = reader.next();
                    if (event == XMLStreamConstants.START_ELEMENT) {
                        String name = reader.getLocalName();
                        if ("edge".equals(name)) {
                            currentEdgeId = reader.getAttributeValue(null, "id");
                            currentFunc = reader.getAttributeValue(null, "function");
                            currentAllowed = new HashSet<>();
                            currentHasExplicit = false;
                            if (currentEdgeId != null && !currentEdgeId.isEmpty()) {
                                edgeIds.add(currentEdgeId);
                                if (!currentEdgeId.startsWith(":")
                                        && (currentFunc == null || !"internal".equals(currentFunc))) {
                                    String edgeName = reader.getAttributeValue(null, "name");
                                    if (edgeName != null && !edgeName.isEmpty()) {
                                        edgeNames.put(currentEdgeId, edgeName);
                                    }
                                }
                            }
                        } else if ("lane".equals(name) && currentEdgeId != null) {
                            if (currentEdgeId.startsWith(":")
                                    || (currentFunc != null && "internal".equals(currentFunc))) {
                                continue;
                            }
                            String allow = reader.getAttributeValue(null, "allow");
                            String disallow = reader.getAttributeValue(null, "disallow");
                            if (allow != null && !allow.isEmpty()) {
                                currentHasExplicit = true;
                                for (String a : allow.split("\\s+")) {
                                    if (permittedClasses == null || permittedClasses.contains(a)) {
                                        currentAllowed.add(a);
                                    }
                                }
                            } else if (disallow != null && !disallow.isEmpty()) {
                                currentHasExplicit = true;
                                if (permittedClasses != null) {
                                    Set<String> laneAllowed = new HashSet<>(permittedClasses);
                                    for (String d : disallow.split("\\s+")) {
                                        laneAllowed.remove(d);
                                    }
                                    currentAllowed.addAll(laneAllowed);
                                }
                            }
                        }
                    } else if (event == XMLStreamConstants.END_ELEMENT && "edge".equals(reader.getLocalName())) {
                        if (currentEdgeId != null && !currentEdgeId.isEmpty()
                                && !currentEdgeId.startsWith(":")
                                && (currentFunc == null || !"internal".equals(currentFunc))) {
                            Set<String> allowed = currentAllowed != null ? currentAllowed : new HashSet<>();
                            if (!currentHasExplicit && permittedClasses != null) {
                                allowed = new HashSet<>(permittedClasses);
                            }
                            if (!allowed.isEmpty()) {
                                edgePermissions.put(currentEdgeId, allowed);
                            }
                        }
                        currentEdgeId = null;
                        currentFunc = null;
                        currentAllowed = null;
                        currentHasExplicit = false;
                    }
                }
            } finally {
                try {
                    reader.close();
                } catch (Exception e) {
                    log.debug("Failed to close XMLStreamReader", e);
                }
            }
        }

        return new NetSummary(edgeNames, edgeIds, edgePermissions);
    }

    /**
     * Clears the in-memory net summary cache.
     */
    public static synchronized void clear() {
        NET_SUMMARY_CACHE.clear();
    }
}
