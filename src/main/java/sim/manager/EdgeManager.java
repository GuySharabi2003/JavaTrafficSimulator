package sim.manager;

import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.eclipse.sumo.libtraci.Edge;
import org.eclipse.sumo.libtraci.StringVector;

/**
 * High-level abstraction over libtraci's {@link Edge} API.
 * <p>
 * This manager collects all edge-related helper methods in one place.
 * It is mainly used to get lists of road edges that are suitable for
 * spawning and routing vehicles, without dealing with TraCI directly
 * in other parts of the code.
 */
public class EdgeManager {
    private static final Logger log = LoggerFactory.getLogger(EdgeManager.class);

    /**
     * Cache for the list of normal edges.
     * The edge set usually does not change during a simulation run,
     * so the list can be built once and reused.
     */
    private List<String> cachedNormalEdges = null;

    /**
     * Cache mapping from edge id to display name (taken from net.xml "name" attribute).
     */
    private java.util.Map<String, String> edgeIdToName = new java.util.HashMap<>();

    /**
     * Lightweight DTO for edge selection in GUI: shows name but keeps id.
     */
    public static class EdgeEntry {
        public final String id;
        public final String name;
        public EdgeEntry(String id, String name) {
            this.id = id;
            this.name = name;
        }
        @Override
        public String toString() {
            return (name != null && !name.isEmpty()) ? name : id;
        }
    }

    /**
     * Returns all edge ids from the current SUMO network, excluding internal edges.
     * <p>
     * Internal edges in SUMO normally start with ":" and represent internal
     * junction connections. These are not useful as spawn edges in this
     * project, so they are filtered out here.
     *
     * @return list of edge ids (may be empty, never {@code null})
     */
    public List<String> getAllNormalEdges() {
        StringVector ids = Edge.getIDList();
        List<String> result = new ArrayList<>();

        for (int i = 0; i < ids.size(); i++) {
            String id = ids.get(i);
            if (!id.startsWith(":")) { // exclude internal edges
                result.add(id);
            }
        }
        return result;
    }

    /**
     * Returns the list of normal edges using a simple in-memory cache.
     * <p>
     * If the cache is still empty, it is filled once using
     * {@link #getAllNormalEdges()}. Subsequent calls reuse the same list.
     * This avoids repeated calls to {@link Edge#getIDList()}.
     *
     * @return cached list of normal edges (may be empty, never {@code null})
     */
    public synchronized List<String> getAllNormalEdgesCached() {
        // Do NOT hit TraCI from arbitrary threads; only return cache if already initialized.
        return (cachedNormalEdges != null) ? cachedNormalEdges : java.util.Collections.emptyList();
    }

    /**
     * Initializes the normal edge cache exactly once by calling TraCI.
     * Intended to be invoked from the simulation thread (e.g., in controller step).
     */
    public synchronized void prefetchAllNormalEdgesOnce() {
        if (cachedNormalEdges == null) {
            cachedNormalEdges = getAllNormalEdges();
        }
    }

    /**
     * Clears the internal cache of normal edges.
     * <p>
     * This can be called when the SUMO network is reloaded or when a new
     * simulation is started and the edge list should be refreshed.
     */
    public synchronized void clearCache() {
        cachedNormalEdges = null;
        edgeIdToName.clear();
    }

    /**
     * Returns all normal edges whose id starts with the given prefix.
     * <p>
     * This is a lightweight way to group edges by a simple naming scheme,
     * for example all edges starting with a certain letter or node id.
     * The method works only on the edge id strings and does not parse
     * the full network graph.
     *
     * @param prefix the prefix the edge id should start with
     * @return list of matching edge ids (may be empty, never {@code null})
     */
    public List<String> getEdgesStartingWith(String prefix) {
        List<String> all = getAllNormalEdgesCached();
        List<String> result = new ArrayList<>();
        for (String id : all) {
            if (id.startsWith(prefix)) {
                result.add(id);
            }
        }
        return result;
    }

    /**
     * Picks a single random normal edge from the network.
     * <p>
     * If there are no normal edges, this method returns {@code null}.
     * This is mainly used for simple experiments where a random start
     * or destination edge is needed.
     *
     * @return a random normal edge id, or {@code null} if no such edge exists
     */
    public String getRandomNormalEdge() {
        List<String> edges = getAllNormalEdgesCached();
        if (edges.isEmpty()) {
            return null;
        }
        int idx = (int) (Math.random() * edges.size());
        return edges.get(idx);
    }

    /**
     * Returns a list containing {@code count} randomly chosen normal edges.
     * <p>
     * Edges may appear multiple times in the result list because the method
     * samples with replacement. For simple tests this behaviour is fine.
     * If a unique set of edges is required, the implementation can be
     * changed later to use a shuffled copy of the cached edge list.
     *
     * @param count how many random edges should be returned
     * @return list with {@code count} random edge ids (may be empty)
     */
    public List<String> getRandomNormalEdges(int count) {
        List<String> edges = getAllNormalEdgesCached();
        List<String> result = new ArrayList<>();
        if (edges.isEmpty() || count <= 0) {
            return result;
        }
        for (int i = 0; i < count; i++) {
            int idx = (int) (Math.random() * edges.size());
            result.add(edges.get(idx));
        }
        return result;
    }

    /**
     * Checks if a given edge id exists in the current SUMO network.
     * <p>
     * This helper can be used to validate configuration values, for example
     * checking if an edge id from a spawn edge whitelist is actually present
     * in the loaded network.
     *
     * @param edgeId the id of the edge to check
     * @return {@code true} if the edge exists, otherwise {@code false}
     */
    public boolean edgeExists(String edgeId) {
        // Use cached edge list to avoid TraCI calls from non-simulation threads
        for (String id : getAllNormalEdgesCached()) {
            if (edgeId.equals(id)) return true;
        }
        return false;
    }

    /**
     * Returns all normal edges that start with the given node id.
     * <p>
     * This method assumes that the from-node is encoded at the beginning
     * of the edge id according to the network naming convention.
     * It is a simple string-based helper and does not inspect the full
     * SUMO network structure.
     *
     * @param fromNode the node id that the edge id should start with
     * @return list of matching edge ids (may be empty, never {@code null})
     */
    public List<String> getEdgesFromNode(String fromNode) {
        List<String> all = getAllNormalEdgesCached();
        List<String> result = new ArrayList<>();
        for (String id : all) {
            if (id.startsWith(fromNode)) {
                result.add(id);
            }
        }
        return result;
    }

    /**
     * Returns the number of normal edges in the current SUMO network.
     *
     * @return number of normal edges (always {@code >= 0})
     */
    public int getNormalEdgeCount() {
        return getAllNormalEdgesCached().size();
    }

    /**
     * Prints a small summary of the edges in the current network to stdout.
     * <p>
     * The summary contains the total number of normal edges and up to ten
     * example edge ids. This is mainly intended as a debugging and
     * inspection helper.
     */
    public void printEdgeSummary() {
        List<String> edges = getAllNormalEdgesCached();
        log.debug("Total normal edges: {}", edges.size());
        if (!edges.isEmpty()) {
            log.debug("Example edges: ");
            for (int i = 0; i < Math.min(10, edges.size()); i++) {
                log.debug("  {}", edges.get(i));
            }
        }
    }

    /**
     * Ensures that the mapping from edge id to human-friendly name is loaded by parsing the active net.xml.
     * The net.xml path is resolved via the currently selected sumocfg.
     */
    private void ensureEdgeNamesLoaded(sim.config.SimConfig cfg) {
        if (!edgeIdToName.isEmpty()) return;
        try {
            String cfgPath = (cfg != null) ? cfg.getSumoConfigFile() : null;
            if (cfgPath == null || cfgPath.isEmpty()) return;
            int idx = cfgPath.lastIndexOf('/');
            String baseDir = (idx > 0) ? cfgPath.substring(0, idx) : ".";
            javax.xml.parsers.DocumentBuilderFactory dbf = javax.xml.parsers.DocumentBuilderFactory.newInstance();
            javax.xml.parsers.DocumentBuilder db = dbf.newDocumentBuilder();
            org.w3c.dom.Document cfgDoc = db.parse(new java.io.File(cfgPath));
            org.w3c.dom.NodeList inputNodes = cfgDoc.getElementsByTagName("input");
            if (inputNodes.getLength() == 0) return;
            org.w3c.dom.Element input = (org.w3c.dom.Element) inputNodes.item(0);
            org.w3c.dom.NodeList netFileNodes = input.getElementsByTagName("net-file");
            if (netFileNodes.getLength() == 0) return;
            String netFileName = ((org.w3c.dom.Element) netFileNodes.item(0)).getAttribute("value");
            if (netFileName == null || netFileName.isEmpty()) return;
            String netPath = baseDir + "/" + netFileName;

            // Nutze zentrale Utility-Methode
            edgeIdToName.putAll(sim.config.XmlConfigParser.parseEdgeNames(netPath));
        } catch (Exception ignore) {
            // If parsing fails, we keep the name map empty and fall back to ids
        }
    }

    /**
     * Returns a list of edges with display names (name from net.xml or id).
     * This is intended for GUI selection lists.
     */
    public java.util.List<EdgeEntry> getNormalEdgesWithNames(sim.config.SimConfig cfg) {
        ensureEdgeNamesLoaded(cfg);
        List<String> ids = getAllNormalEdgesCached();
        java.util.List<EdgeEntry> out = new java.util.ArrayList<>();
        for (String id : ids) {
            String name = edgeIdToName.getOrDefault(id, "");
            out.add(new EdgeEntry(id, name));
        }
        return out;
    }

}
