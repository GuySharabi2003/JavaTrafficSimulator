package sim.config;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.File;
import java.util.HashMap;
import java.util.Map;

/**
 * Shared cache for parsed SUMO net.xml documents to avoid repeated parsing.
 */
public final class NetXmlCache {
    private static final Map<String, Document> NET_DOC_CACHE = new HashMap<>();

    private NetXmlCache() {}

    private static DocumentBuilder newDocumentBuilder() throws Exception {
        DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
        try { dbf.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false); } catch (Exception ignored) {}
        try { dbf.setFeature("http://xml.org/sax/features/external-general-entities", false); } catch (Exception ignored) {}
        try { dbf.setFeature("http://xml.org/sax/features/external-parameter-entities", false); } catch (Exception ignored) {}
        dbf.setXIncludeAware(false);
        dbf.setExpandEntityReferences(false);
        return dbf.newDocumentBuilder();
    }

    public static synchronized Document getNetDocument(String netPath) throws Exception {
        if (netPath == null || netPath.isEmpty()) {
            return null;
        }
        Document cached = NET_DOC_CACHE.get(netPath);
        if (cached != null) {
            return cached;
        }
        DocumentBuilder db = newDocumentBuilder();
        Document doc = db.parse(new File(netPath));
        NET_DOC_CACHE.put(netPath, doc);
        return doc;
    }

    public static String resolveNetPathFromConfig(SimConfig cfg) throws Exception {
        if (cfg == null) return null;
        String cfgPath = cfg.getSumoConfigFile();
        if (cfgPath == null || cfgPath.isEmpty()) return null;
        int idx = cfgPath.lastIndexOf('/');
        String baseDir = (idx > 0) ? cfgPath.substring(0, idx) : ".";

        DocumentBuilder db = newDocumentBuilder();
        Document cfgDoc = db.parse(new File(cfgPath));
        NodeList inputNodes = cfgDoc.getElementsByTagName("input");
        if (inputNodes.getLength() == 0) return null;
        Element input = (Element) inputNodes.item(0);
        NodeList netFileNodes = input.getElementsByTagName("net-file");
        if (netFileNodes.getLength() == 0) return null;
        String netFileName = ((Element) netFileNodes.item(0)).getAttribute("value");
        if (netFileName == null || netFileName.isEmpty()) return null;
        return baseDir + "/" + netFileName;
    }

    public static Document getNetDocumentForConfig(SimConfig cfg) throws Exception {
        String netPath = resolveNetPathFromConfig(cfg);
        return netPath != null ? getNetDocument(netPath) : null;
    }

    public static synchronized void clear() {
        NET_DOC_CACHE.clear();
    }
}
