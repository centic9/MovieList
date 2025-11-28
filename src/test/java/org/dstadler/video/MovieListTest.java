package org.dstadler.video;

import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertNotNull;

class MovieListTest {
    @Test
    void testPOI() throws IOException {
        // some basic test to ensure newer versions of
        // Apache POI are not broken
        try (Workbook wb = new XSSFWorkbook()) {
            assertNotNull(wb);
        }
    }
}