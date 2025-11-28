package org.dstadler.video;

import org.junit.jupiter.api.Test;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class IMDBTest {
    @Test
    void testAPI() {
        /*InputStream inputStream = getClass().getResourceAsStream("/nl/stil4m/imdb/parsing.properties");
        Properties properties = new Properties();
        properties.load(inputStream);
        IMDBFactory factory = new IMDBFactory();
        IMDB imdb = factory.createInstance(properties);
        List<SearchResult> results = imdb.search("Zwei glorreiche Halunken (1966)");
        System.out.println(ToStringBuilder.reflectionToString(results));*/
    }

    @Test
    void testHTMLUnit() {
        // https://www.imdb.com/find?ref_=nv_sr_fn&q=Zwei+glorreiche+Halunken+(1966)&s=tt
        /*try (WebClient webClient = HtmlUnitUtils.createWebClient(true)) {
            HtmlPage page = webClient.getPage("https://www.imdb.com/find?ref=nv_sr_fn&q=Zwei+glorreiche+Halunken+(1966)&s=tt");
            System.out.println(page.asText());
        }*/
    }

    @Test
    void testIMDBAPI() throws IOException {
        IMDB.Title lookup = IMDB.lookup("Zwei glorreiche Halunken (1966)");
        assertNotNull(lookup);
        assertNotNull(lookup.getName());
        assertNotNull(lookup.getImage());
    }

    @Test
    void testIMDBAPINotFound() throws IOException {
        IMDB.Title lookup = IMDB.lookup("laisjdfoq324hafehasohaslkajsdlas aslkjdlas askd");
        assertNull(lookup);
    }

    @Test
    void testIMDBPart() throws IOException {
        IMDB.Title lookup = IMDB.lookup("The Untouchables");
        assertNotNull(lookup);
        assertNotNull(lookup.getName(), "Did not find a name, had result: " + lookup);
        assertNotNull(lookup.getImage(), "Did not find an image, had result: " + lookup.getName() + "/" + lookup.getImage());
    }
}
