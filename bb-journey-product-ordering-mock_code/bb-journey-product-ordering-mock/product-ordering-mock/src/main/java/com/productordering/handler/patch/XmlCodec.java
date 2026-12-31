--- a/src/main/java/com/productordering/handler/patch/XmlCodec.java
+++ b/src/main/java/com/productordering/handler/patch/XmlCodec.java
@@ -96,5 +96,6 @@
             XMLStreamWriter writer = XMLOutputFactory.newInstance().createXMLStreamWriter(out, "UTF-8");
             writer.writeStartDocument("UTF-8", "1.0");
-            writeElement(writer, rootName, node);
+            writer.writeCharacters("\n");
+            writeElement(writer, rootName, node, 0);
             writer.writeEndDocument();
             writer.close();
@@ -105,11 +106,13 @@
     }
 
-    private static void writeElement(XMLStreamWriter writer, String name, JsonNode node) throws XMLStreamException {
+    private static void writeElement(XMLStreamWriter writer, String name, JsonNode node, int depth)
+            throws XMLStreamException {
         if (node.isArray()) {
             for (JsonNode element : node) {
-                writeElement(writer, name, element);
+                writeElement(writer, name, element, depth);
             }
             return;
         }
+        indent(writer, depth);
         writer.writeStartElement(name);
         if (node.isObject()) {
@@ -125,6 +128,10 @@
                 }
             }
-            for (var child : children) {
-                writeElement(writer, child.getKey().replaceFirst("^@", ""), child.getValue());
+            if (!children.isEmpty()) {
+                writer.writeCharacters("\n");
+                for (var child : children) {
+                    writeElement(writer, child.getKey().replaceFirst("^@", ""), child.getValue(), depth + 1);
+                }
+                indent(writer, depth);
             }
         } else if (!node.isNull()) {
@@ -132,4 +139,9 @@
         }
         writer.writeEndElement();
+        writer.writeCharacters("\n");
+    }
+
+    private static void indent(XMLStreamWriter writer, int depth) throws XMLStreamException {
+        writer.writeCharacters("  ".repeat(depth));
     }
 }
