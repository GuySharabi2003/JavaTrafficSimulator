package sim.config;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.File;
import java.util.*;

public class XmlConfigParser {
    // Parse net.xml and return Map<edgeId, edgeName>
    public static Map<String, String> parseEdgeNames(String netXmlPath) throws Exception {
        return NetXmlCache.getEdgeNames(netXmlPath);
    }

    // Parse routes.rou.xml and return List<routeId>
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

    // Parse vehicleTypes.add.xml and return Map<typeId, vClass>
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
