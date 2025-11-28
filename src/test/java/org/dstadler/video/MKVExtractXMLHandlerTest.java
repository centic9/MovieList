package org.dstadler.video;

import org.junit.jupiter.api.Test;
import org.xml.sax.SAXException;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Iterator;
import java.util.SortedMap;
import java.util.SortedSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MKVExtractXMLHandlerTest {
    @Test
    void testParse() throws IOException, SAXException {
        try (InputStream str = new FileInputStream("src/test/resources/tags.xml")) {
            MKVExtractXMLHandler handler = new MKVExtractXMLHandler();
            SortedMap<String, SortedSet<String>> map = handler.parseContent(str);
            assertTrue(map.containsKey(MKVExtractXMLHandler.LANGUAGE), "Had: " + map);
            SortedSet<String> langs = map.get(MKVExtractXMLHandler.LANGUAGE);
            assertEquals(1, langs.size());
            assertEquals("ger", langs.iterator().next());
        }
    }

    @Test
    void testParse2() throws IOException, SAXException {
        try (InputStream str = new FileInputStream("src/test/resources/tags2.xml")) {
            MKVExtractXMLHandler handler = new MKVExtractXMLHandler();
            SortedMap<String, SortedSet<String>> map = handler.parseContent(str);
            assertTrue(map.containsKey(MKVExtractXMLHandler.LANGUAGE), "Had: " + map);
            SortedSet<String> langs = map.get(MKVExtractXMLHandler.LANGUAGE);
            assertEquals(2, langs.size());
            Iterator<String> iterator = langs.iterator();
            assertEquals("eng", iterator.next());
            assertEquals("ger", iterator.next());
        }
    }
}
