package com.example.converter;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.*;
import com.fasterxml.jackson.dataformat.yaml.YAMLMapper;
import java.io.*;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.*;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.*;
import javax.xml.validation.SchemaFactory;
import org.springframework.stereotype.Service;
import org.w3c.dom.*;
import org.xml.sax.InputSource;

@Service
public class ConvertService {
    private final ObjectMapper json = new ObjectMapper();
    private final ObjectMapper yaml = new YAMLMapper();

    public String convert(String input, String from, String to, String xsd) throws Exception {
        if (input == null || input.isBlank()) throw new IllegalArgumentException("Input is empty.");
        boolean useXsd = xsd != null && !xsd.isBlank();

        JsonNode tree = switch (from) {
            case "xml" -> readXml(input);
            case "json" -> json.readTree(input);
            case "yaml" -> yaml.readTree(input);
            default -> throw new IllegalArgumentException("Unknown format: " + from);
        };
        if (useXsd && from.equals("xml")) validate(input, xsd);

        String output = switch (to) {
            case "check" -> "Valid " + from.toUpperCase() + (useXsd && from.equals("xml") ? " (matches the XSD)" : "");
            case "xml" -> writeXml(tree);
            case "json" -> json.writerWithDefaultPrettyPrinter().writeValueAsString(tree);
            case "yaml" -> yaml.writeValueAsString(tree);
            default -> throw new IllegalArgumentException("Unknown format: " + to);
        };
        if (useXsd && to.equals("xml")) validate(output, xsd);
        return output;
    }

    private DocumentBuilderFactory factory() throws Exception {
        var f = DocumentBuilderFactory.newInstance();
        f.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        return f;
    }

    private JsonNode readXml(String xml) throws Exception {
        var doc = factory().newDocumentBuilder().parse(new InputSource(new StringReader(xml)));
        Element root = doc.getDocumentElement();
        ObjectNode result = json.createObjectNode();
        result.set(root.getTagName(), toJson(root));
        return result;
    }

    // Attributes become "@name", text next to attributes or children becomes "#text"
    private JsonNode toJson(Element el) {
        ObjectNode obj = json.createObjectNode();
        var attrs = el.getAttributes();
        for (int i = 0; i < attrs.getLength(); i++)
            obj.put("@" + attrs.item(i).getNodeName(), attrs.item(i).getNodeValue());

        StringBuilder text = new StringBuilder();
        for (Node n = el.getFirstChild(); n != null; n = n.getNextSibling()) {
            if (n instanceof Element child) {
                String name = child.getTagName();
                JsonNode value = toJson(child);
                JsonNode old = obj.get(name);
                if (old == null) obj.set(name, value);
                else if (old instanceof ArrayNode list) list.add(value);
                else obj.putArray(name).add(old).add(value);
            } else if (n instanceof Text t) {
                text.append(t.getData());
            }
        }
        String t = text.toString().trim();
        if (obj.isEmpty()) return new TextNode(t);
        if (!t.isEmpty()) obj.put("#text", t);
        return obj;
    }

    private String writeXml(JsonNode tree) throws Exception {
        Document doc = factory().newDocumentBuilder().newDocument();
        String rootName = "root";
        JsonNode value = tree;
        if (tree.isObject() && tree.size() == 1) {
            String key = tree.fieldNames().next();
            if (!tree.get(key).isArray()) {
                rootName = key;
                value = tree.get(key);
            }
        }
        Element root = doc.createElement(rootName);
        doc.appendChild(root);
        if (value.isArray()) for (JsonNode item : value) add(root, "item", item);
        else fill(root, value);

        Transformer t = TransformerFactory.newInstance().newTransformer();
        t.setOutputProperty(OutputKeys.INDENT, "yes");
        t.setOutputProperty("{http://xml.apache.org/xslt}indent-amount", "2");
        var out = new StringWriter();
        t.transform(new DOMSource(doc), new StreamResult(out));
        return out.toString();
    }

    private void fill(Element el, JsonNode value) {
        if (!value.isObject()) {
            if (!value.isNull()) el.appendChild(el.getOwnerDocument().createTextNode(value.asText()));
            return;
        }
        value.fields().forEachRemaining(f -> {
            String key = f.getKey();
            JsonNode v = f.getValue();
            if (key.startsWith("@")) el.setAttribute(key.substring(1), v.asText());
            else if (key.equals("#text")) el.appendChild(el.getOwnerDocument().createTextNode(v.asText()));
            else if (v.isArray()) for (JsonNode item : v) add(el, key, item);
            else add(el, key, v);
        });
    }

    private void add(Element parent, String name, JsonNode value) {
        Element child = parent.getOwnerDocument().createElement(name);
        parent.appendChild(child);
        fill(child, value);
    }

    private void validate(String xml, String xsd) throws Exception {
        var f = SchemaFactory.newInstance(XMLConstants.W3C_XML_SCHEMA_NS_URI);
        f.setProperty(XMLConstants.ACCESS_EXTERNAL_DTD, "");
        f.setProperty(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
        var validator = f.newSchema(new StreamSource(new StringReader(xsd))).newValidator();
        validator.validate(new StreamSource(new StringReader(xml)));
    }
}
