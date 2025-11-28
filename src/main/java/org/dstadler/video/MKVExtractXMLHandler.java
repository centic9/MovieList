package org.dstadler.video;

import org.dstadler.commons.xml.AbstractSimpleContentHandler;

import java.util.SortedSet;
import java.util.TreeSet;

public class MKVExtractXMLHandler extends AbstractSimpleContentHandler<String, SortedSet<String>> {
    private static final String TAG_SIMPLE = "Simple";
    private static final String TAG_NAME = "Name";
    private static final String TAG_STRING = "String";

    public static final String LANGUAGE = "LANGUAGE";

    private String name;
    private String string;

    @Override
    public void endElement(String uri, String localName, String qName) {
        switch (localName) {
            case TAG_SIMPLE:
                configs.computeIfAbsent(name, s -> new TreeSet<>()).
                        add(string);
                break;
            case TAG_NAME:
                name = characters.toString().trim();
                break;
            case TAG_STRING:
                string = characters.toString().trim();
                break;
            default:
        }

        characters.setLength(0);
    }
}
