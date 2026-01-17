package sim.config;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.File;
import java.util.*;

public class XmlConfigParser {
    /**
     * Parses net.xml and returns a map of edge IDs to edge names.
     *
     * @param netXmlPath path to the net.xml file
     * @return map of edge IDs to display names
     * @throws Exception if parsing fails
     */
    public static Map<String, String> parseEdgeNames(String netXmlPath) throws Exception {
        return NetXmlCache.getEdgeNames(netXmlPath);
    }

    /**
     * Parses routes.rou.xml and returns a list of route IDs.
     *
     * @param routesXmlPath path to the routes file
     * @return list of route IDs
     * @throws Exception if parsing fails
     */
    public static List<String> parseRouteIds(String routesXmlPath) throws Exception {
        List<String> routeIds = new ArrayList<>();
        Document doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(new File(routesXmlPath));
        NodeList routeList = doc.getElementsByTagName("route");
        for (int i = 0; i < routeList.getLength(); i++) {
            Element route = (Element) routeList.item(i);
            String id = route.getAttribute("id");
            if (id != null && !id.isEmpty()) {
                routeIds.add(id);
            }
        }
        return routeIds;
    }

    /**
     * Parses vehicleTypes.add.xml and returns a map of type IDs to vClass.
     *
     * @param vehicleTypesXmlPath path to the vehicle types file
     * @return map of type IDs to vClass values
     * @throws Exception if parsing fails
     */
    public static Map<String, String> parseVehicleTypes(String vehicleTypesXmlPath) throws Exception {
        Map<String, String> typeIdToVClass = new HashMap<>();
        Document doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(new File(vehicleTypesXmlPath));
        NodeList typeList = doc.getElementsByTagName("vType");
        for (int i = 0; i < typeList.getLength(); i++) {
            Element vType = (Element) typeList.item(i);
            String id = vType.getAttribute("id");
            String vClass = vType.getAttribute("vClass");
            if (id != null && !id.isEmpty() && vClass != null && !vClass.isEmpty()) {
                typeIdToVClass.put(id, vClass);
            }
        }
        return typeIdToVClass;
    }
}
