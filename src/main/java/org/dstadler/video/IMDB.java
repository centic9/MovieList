package org.dstadler.video;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.base.Preconditions;
import org.apache.commons.lang3.StringUtils;
import org.dstadler.commons.http5.HttpClientWrapper5;
import org.dstadler.commons.logging.jdk.LoggerFactory;

import java.io.IOException;
import java.util.logging.Logger;

public class IMDB {
    private final static Logger log = LoggerFactory.make();

    private final static String SEARCH_URL = "https://sg.media-imdb.com/suggests/";

    public static class Title {
        private final String name;
        private final String image;

        public Title(String name, String image) {
            this.name = name;
            this.image = image;
        }

        public String getName() {
            return name;
        }

        public String getImage() {
            return image;
        }
    }

    public static Title lookup(String search) throws IOException {
        // https://sg.media-imdb.com/suggests/z/Zwei+glorreiche+Halunken+(1966).json
        String result = HttpClientWrapper5.retrieveData(SEARCH_URL + search.substring(0, 1).toLowerCase() + "/" +
                // just do simple URI escaping for now, we'll see if we need more advanced one or not
                search.replaceAll("Part I+", "").
                        replace(" ", "+").
                        replace("[", "").
                        replace("]", "") +
                ".json");

        int start = result.indexOf('{');
        Preconditions.checkState(start > 0, "Had: %s", result);

        String json = StringUtils.removeEnd(result.substring(start), ")");

        ObjectMapper mapper = new ObjectMapper();
        JsonNode node = mapper.readTree(json);

        if(node.get("d") != null && node.get("d").size() > 0) {
            JsonNode item = node.get("d").get(0);
            String image = null;
            if(item.get("i") != null && item.get("i").size() > 0) {
                image = item.get("i").get(0).asText();
            }

            String title = item.get("l").asText();
            log.info("Found: '" + title + "' for search '" + search + "', image " + image + ", json: " + json);

            return new Title(title, image);
        }

        return null;
    }

/* Result-Format, see also https://stackoverflow.com/questions/1966503/does-imdb-provide-an-api

imdb$Zwei_Himmelhunde(
{
   "v" : 1,
   "q" : "Zwei_Himmelhunde",
   "d" : [
      {
         "q" : "feature",
         "i" : [
            "https://m.media-amazon.com/images/M/MV5BMzQ2YmZmOTgtODE5YS00YWIwLTg2MGItMTc4NzAzMzQ0NzJkXkEyXkFqcGdeQXVyMjU5OTg5NDc@._V1_.jpg",
            863,
            1200
         ],
         "id" : "tt0069095",
         "y" : 1972,
         "l" : "All the Way Boys",
         "s" : "Terence Hill, Bud Spencer"
      },
      {
         "s" : "Giuliano Gemma, George Eastman",
         "q" : "feature",
         "i" : [
            "https://m.media-amazon.com/images/M/MV5BMjE3MWQ3Y2EtZGFkMS00YmUwLWI5NzYtYmYyOWMxMzFkYTI5XkEyXkFqcGdeQXVyNDgyMTg5ODc@._V1_.jpg",
            780,
            1142
         ],
         "y" : 1972,
         "l" : "Amigo, Stay Away",
         "id" : "tt0068203"
      },
      {
         "s" : "Brad Harris, Giancarlo Prete",
         "id" : "tt0074160",
         "y" : 1975,
         "l" : "Antonio e Placido - Attenti ragazzi... chi rompe paga",
         "i" : [
            "https://m.media-amazon.com/images/M/MV5BYjc5NWEzYjMtYjA2My00ZDhjLWEwNTEtNGUwZjVmOThlOTY1XkEyXkFqcGdeQXVyMTY5MDE5NA@@._V1_.jpg",
            542,
            803
         ],
         "q" : "feature"
      },
      {
         "l" : "Himmelhunde",
         "y" : 1942,
         "id" : "tt0159476",
         "q" : "feature",
         "s" : "Malte Jaeger, Waldemar Leitgeb"
      }
   ]
}
)
         */
}
