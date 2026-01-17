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
        Document doc = NetXmlCache.getNetDocument(netXmlPath);
        return parseEdgeNames(doc);
    }

    public static Map<String, String> parseEdgeNames(Document doc) {
        Map<String, String> edgeIdToName = new HashMap<>();
        if (doc == null) return edgeIdToName;
        NodeList edgeList = doc.getElementsByTagName("edge");
        for (int i = 0; i < edgeList.getLength(); i++) {
            Element edge = (Element) edgeList.item(i);
            String idAttr = edge.getAttribute("id");
            String func = edge.getAttribute("function");
            if (idAttr == null || idAttr.isEmpty()) continue;
            if (idAttr.startsWith(":")) continue;
            if (func != null && !func.isEmpty() && func.equals("internal")) continue;
            String name = edge.getAttribute("name");
            if (name != null && !name.isEmpty()) {
                edgeIdToName.put(idAttr, name);
            }
        }
        return edgeIdToName;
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
