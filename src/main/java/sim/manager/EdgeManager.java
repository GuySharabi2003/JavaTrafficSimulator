package sim.manager;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.sumo.libtraci.Edge;
import org.eclipse.sumo.libtraci.StringVector;

/**
 * High-level abstraction over libtraci's Edge API.
 * Provides simple access to edge ids.
 */
public class EdgeManager {

    /**
     * Returns all edge ids from the current SUMO network.
     *
     * @return list of edge ids (may be empty, never null)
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

}
