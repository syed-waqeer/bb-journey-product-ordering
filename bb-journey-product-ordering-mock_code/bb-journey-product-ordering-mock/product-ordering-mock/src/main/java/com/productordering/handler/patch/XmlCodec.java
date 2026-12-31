package com.productordering.handler.patch;

import com.productordering.exception.ApiException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;

import javax.xml.XMLConstants;
import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLOutputFactory;
import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamReader;
import javax.xml.stream.XMLStreamWriter;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Converts between XML and JSON the way the OpenAPI spec maps them: "@type"
 * becomes the attribute type="...", and a list becomes repeated elements.
 */
public final class XmlCodec {

    private static final int MAX_DEPTH = 100;

    private XmlCodec() {
    }

    public static ObjectNode read(String rootName, byte[] xml) {
        XMLInputFactory factory = XMLInputFactory.newInstance();
        // No DTDs or external entities, which blocks XXE attacks
        factory.setProperty(XMLInputFactory.SUPPORT_DTD, false);
        factory.setProperty(XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES, false);
        try {
            XMLStreamReader reader = factory.createXMLStreamReader(new ByteArrayInputStream(xml));
            while (reader.next() != XMLStreamConstants.START_ELEMENT) {
                if (reader.getEventType() == XMLStreamConstants.DTD) {
                    throw ApiException.badRequest("DTDs are not allowed");
                }
            }
            if (!reader.getLocalName().equals(rootName)) {
                throw ApiException.badRequest("The root element must be <" + rootName + ">");
            }
            JsonNode root = readElement(reader, 0);
            while (reader.hasNext()) {
                reader.next(); // finds anything illegal after the root element
            }
            return root instanceof ObjectNode object ? object : JsonNodeFactory.instance.objectNode();
        } catch (XMLStreamException e) {
            throw ApiException.badRequest("The body is not valid XML");
        }
    }

    private static JsonNode readElement(XMLStreamReader reader, int depth) throws XMLStreamException {
        if (depth > MAX_DEPTH) {
            throw ApiException.badRequest("The XML is nested too deeply");
        }
        ObjectNode object = JsonNodeFactory.instance.objectNode();
        String nil = reader.getAttributeValue(XMLConstants.W3C_XML_SCHEMA_INSTANCE_NS_URI, "nil");
        for (int i = 0; i < reader.getAttributeCount(); i++) {
            String namespace = reader.getAttributeNamespace(i);
            if (namespace == null || namespace.isEmpty()) {
                object.put("@" + reader.getAttributeLocalName(i), reader.getAttributeValue(i));
            }
        }
        StringBuilder text = new StringBuilder();
        while (reader.next() != XMLStreamConstants.END_ELEMENT) {
            if (reader.isStartElement()) {
                String name = reader.getLocalName();
                JsonNode value = readElement(reader, depth + 1);
                JsonNode existing = object.get(name);
                if (existing == null) {
                    object.set(name, value);
                } else if (existing instanceof ArrayNode array) {
                    array.add(value);
                } else {
                    object.set(name, JsonNodeFactory.instance.arrayNode().add(existing).add(value));
                }
            } else if (reader.isCharacters()) {
                text.append(reader.getText());
            }
        }
        if ("true".equals(nil) || "1".equals(nil)) {
            return JsonNodeFactory.instance.nullNode();
        }
        return object.isEmpty() ? JsonNodeFactory.instance.textNode(text.toString()) : object;
    }

    public static byte[] write(String rootName, JsonNode node) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try {
            XMLStreamWriter writer = XMLOutputFactory.newInstance().createXMLStreamWriter(out, "UTF-8");
            writer.writeStartDocument("UTF-8", "1.0");
            writer.writeCharacters("\n");
            writeElement(writer, rootName, node, 0);
            writer.writeEndDocument();
            writer.close();
        } catch (XMLStreamException e) {
            throw new IllegalStateException("Could not write XML", e);
        }
        return out.toByteArray();
    }

    private static void writeElement(XMLStreamWriter writer, String name, JsonNode node, int depth)
            throws XMLStreamException {
        if (node.isArray()) {
            for (JsonNode element : node) {
                writeElement(writer, name, element, depth);
            }
            return;
        }
        indent(writer, depth);
        writer.writeStartElement(name);
        if (node.isObject()) {
            // Attributes have to be written before any child element
            List<Map.Entry<String, JsonNode>> children = new ArrayList<>();
            var fields = node.fields();
            while (fields.hasNext()) {
                var field = fields.next();
                if (field.getKey().startsWith("@") && field.getValue().isValueNode()) {
                    writer.writeAttribute(field.getKey().substring(1), field.getValue().asText());
                } else {
                    children.add(field);
                }
            }
            if (!children.isEmpty()) {
                writer.writeCharacters("\n");
                for (var child : children) {
                    writeElement(writer, child.getKey().replaceFirst("^@", ""), child.getValue(), depth + 1);
                }
                indent(writer, depth);
            }
        } else if (!node.isNull()) {
            writer.writeCharacters(node.asText());
        }
        writer.writeEndElement();
        writer.writeCharacters("\n");
    }

    private static void indent(XMLStreamWriter writer, int depth) throws XMLStreamException {
        writer.writeCharacters("  ".repeat(depth));
    }
}
