package org.dstadler.video;

import com.google.common.base.Preconditions;
import org.apache.commons.exec.CommandLine;
import org.apache.commons.io.FileUtils;
import org.apache.commons.io.FilenameUtils;
import org.apache.commons.io.IOUtils;
import org.apache.commons.io.filefilter.NotFileFilter;
import org.apache.commons.io.filefilter.SuffixFileFilter;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.Strings;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.ClientAnchor;
import org.apache.poi.ss.usermodel.CreationHelper;
import org.apache.poi.ss.usermodel.Drawing;
import org.apache.poi.ss.usermodel.PageMargin;
import org.apache.poi.ss.usermodel.Picture;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.dstadler.commons.arrays.ArrayUtils;
import org.dstadler.commons.exec.ExecutionHelper;
import org.dstadler.commons.logging.jdk.LoggerFactory;
import org.dstadler.commons.net.UrlUtils;
import org.dstadler.commons.util.DocumentStarter;
import org.xml.sax.SAXException;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.FilenameFilter;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Date;
import java.util.Map;
import java.util.SortedMap;
import java.util.SortedSet;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.BiFunction;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MovieList {
    private final static Logger log = LoggerFactory.make();

    private static final String[] EXCLUDED_EXTENSIONS = {
            ".jpg",
            ".png",
            ".gif",
            ".zip",
            ".srt",
            ".txt",
            ".rar",
            ".BUP",
            ".IFO",
            ".html",
            ".rip",
            ".kdvd",
            ".kdenlive",
            ".xml",
            ".cue",
            ".bin",
            ".sfv",
            ".idx",
            ".nfo",
            ".kaviprj",
            ".jbf",
            ".dvdrip-info",
            "Thumbs.db",
            "sub"
    };
    private static final Pattern PATTERN_FFPROBE_LANGUAGE = Pattern.compile("\\s+LANGUAGE\\s+:\\s+([a-z]+)");
    private static final Pattern PATTERN_FFPROBE_LANG = Pattern.compile("1\\|([a-z]{3})");

    public static void main(String[] args) throws IOException, SAXException {
        LoggerFactory.initLogging();

        if(args.length != 1) {
            log.severe("Usage: MovieList <directory>");
            return;
        }

        File directory = new File(args[0]);
        if(!directory.exists() || !directory.isDirectory()) {
            log.severe("Specified location " + args[0] + " is not a directory");
            return;
        }

        File xlsx = new File("build/MovieList.xlsx");
        writeMovieListToFile(directory, xlsx);

        new DocumentStarter().openFile(xlsx);
    }

    private static void writeMovieListToFile(File directory, File xlsx) throws IOException, SAXException {
        try (Workbook wb = new XSSFWorkbook()) {
            Sheet sheet = wb.createSheet("Movies");

            Row headerRow = sheet.createRow(0);
            headerRow.createCell(0).setCellValue("Title");
            headerRow.createCell(1).setCellValue("Lang");
            headerRow.createCell(2).setCellValue("Type");
            headerRow.createCell(3).setCellValue("Path");
            headerRow.createCell(4).setCellValue("Image");
            headerRow.createCell(5).setCellValue("Properties");

            int count = populate(sheet, directory, wb::addPicture, directory, "");

            sheet.setColumnWidth(0, 48*256);
            sheet.setColumnWidth(1, 10*256);
            sheet.setColumnWidth(2, 5*256);
            sheet.setColumnWidth(3, 9*256);

            for(int colNum = 4;colNum < 10;colNum++) {
                sheet.autoSizeColumn(colNum);
            }

            sheet.createRow(sheet.getLastRowNum() + 2).
                    createCell(0).
                    setCellValue("Created on " + new Date());

            sheet.setPrintGridlines(true);
            //sheet.setPrintRowAndColumnHeadings(true);
            /*sheet.getPrintSetup().setHeaderMargin(0.5);
            sheet.getPrintSetup().setFooterMargin(0.5);*/
            sheet.setMargin(PageMargin.TOP, 0.5);
            sheet.setMargin(PageMargin.BOTTOM, 0.5);
            sheet.setMargin(PageMargin.LEFT, 0.6);
            sheet.setMargin(PageMargin.RIGHT, 0.6);

            wb.setPrintArea(0, 0, 3, 0, sheet.getLastRowNum());

            sheet.setAutoFilter(new CellRangeAddress(0, 0, 0, 3));

            try (OutputStream out = new FileOutputStream(xlsx)) {
                wb.write(out);
            }

            log.info("Wrote information about " + count + " movies to " + xlsx.getAbsolutePath());
        }
    }

    private static int populate(Sheet sheet, File directory,
                                BiFunction<byte[], Integer, Integer> addPicture, File rootDirectory,
                                String subDir) throws IOException, SAXException {
        File[] files = directory.listFiles((FilenameFilter) new NotFileFilter(new SuffixFileFilter(EXCLUDED_EXTENSIONS)));
        int count = 0;
        Preconditions.checkNotNull(files, "Could not read files in directory %s", directory);

        // sort list of files case-insensitive
        Arrays.sort(files, (o1, o2) -> o1.getName().compareToIgnoreCase(o2.getName()));

        for (File file : files) {
            /*if(count > 15) {
                break;
            }*/

            // recurse into sub-directories
            if(file.isDirectory()) {
                // ignore some directories
                if(file.getName().equals("log") || file.getName().equals("thumbs")) {
                    continue;
                }

                final String newSubDir;
                if (subDir.equals("VIDEO_TS")) {
                    newSubDir = subDir;
                } else {
                    newSubDir = subDir + file.getName() + "/";
                }
                count += populate(sheet, file, addPicture, rootDirectory, newSubDir);
                continue;
            }

            String movieName = subDir + file.getName()
                    .replace(".BluRay", "")
                    .replace("-720p", "")
                    .replace(".720p", "")
                    .replace(".BrRip", "")
                    .replace(".x264", "")
                    .replace(".YIFY", "")
                    .replace(".ZeuS", "")
                    .replace("-xvid", "")
                    .replace(".XviD", "")
                    .replace(".BRRip", "")
                    .replace(".1080pCrew", "");
            String extension = FilenameUtils.getExtension(file.getName());

            Row row = sheet.createRow(sheet.getLastRowNum() + 1);
            Cell nameCell = row.createCell(0);
            nameCell.setCellValue(Strings.CS.removeEnd(movieName, "." + extension));

            // extract some audio/video information
            final SortedMap<String, SortedSet<String>> map;
            if(extension.equalsIgnoreCase("mkv")) {
                map = populateFromMKV(file, row);
            } else {
                map = populateFromOthers(file, row);
            }

            Cell extCell = row.createCell(2);
            extCell.setCellValue(extension);

            Cell pathCell = row.createCell(3);
            pathCell.setCellValue(Strings.CS.removeStart(file.getAbsolutePath(), rootDirectory.getAbsolutePath() + "/"));

            // try to find a matching image
            //populateFromIMDB(sheet, creationHelper, addPicture, movieName, extension, row);

            if(map != null) {
                int colNum = 5;
                for (Map.Entry<String, SortedSet<String>> entry : map.entrySet()) {
                    Cell propCell = row.createCell(colNum);
                    propCell.setCellValue(entry.getKey() + "=" + entry.getValue().toString());
                    colNum++;
                }
            }

            count++;
        }

        return count;
    }

    private static final File IMAGE_CACHE_DIR = new File("/tmp/images");

    private static void populateFromIMDB(Sheet sheet, CreationHelper creationHelper, BiFunction<byte[], Integer, Integer> addPicture, String movieName, String extension, Row row) throws IOException {
        IMDB.Title title = IMDB.lookup(Strings.CS.removeEnd(movieName, "." + extension));
        if(title != null && StringUtils.isNotBlank(title.getImage())) {
            Preconditions.checkState(IMAGE_CACHE_DIR.exists() || IMAGE_CACHE_DIR.mkdirs(),
                    "Failed to create directory %s", IMAGE_CACHE_DIR);

            final byte[] imageBytes;
            File cacheFile = new File(IMAGE_CACHE_DIR, movieName);
            if(cacheFile.exists()) {
                log.info("Using cached image " + cacheFile + " for " + title.getImage());
                imageBytes = FileUtils.readFileToByteArray(cacheFile);
            } else {
                log.info("Retrieving image " + title.getImage());
                imageBytes = UrlUtils.retrieveRawData(title.getImage(), 60_000);

                FileUtils.writeByteArrayToFile(cacheFile, imageBytes);
            }

            final Drawing<?> drawing = sheet.createDrawingPatriarch();

            final ClientAnchor anchor = creationHelper.createClientAnchor();
            anchor.setAnchorType(ClientAnchor.AnchorType.MOVE_AND_RESIZE);

            final int pictureIndex = addPicture.apply(imageBytes, Workbook.PICTURE_TYPE_JPEG);

            // set a useful size
            row.setHeightInPoints(100);

            anchor.setCol1(4);
            anchor.setRow1(row.getRowNum());
            anchor.setRow2(row.getRowNum());
            anchor.setCol2(4);

            final Picture pict = drawing.createPicture(anchor, pictureIndex);
            pict.resize(1, 1);
        }
    }

    private static SortedMap<String, SortedSet<String>> populateFromMKV(File file, Row row) throws IOException, SAXException {
        final SortedMap<String, SortedSet<String>> map;
        File tagFile = File.createTempFile("MKVExtractTag", ".xml");

        try (InputStream inStr = runMKVExtractTags(file, tagFile)) {
            String ret = IOUtils.toString(inStr, StandardCharsets.UTF_8);
            if (StringUtils.isNotBlank(ret)) {
                log.info("Had result: " + ret);
            }
        }

        if(tagFile.length() > 0) {
            try (InputStream str = new FileInputStream(tagFile)) {
                map = new MKVExtractXMLHandler().parseContent(str);
                if (map.containsKey(MKVExtractXMLHandler.LANGUAGE)) {
                    Cell langCell = row.createCell(1);
                    SortedSet<String> langs = map.get(MKVExtractXMLHandler.LANGUAGE);
                    langCell.setCellValue(ArrayUtils.toString(langs.toArray(), ",", "", ""));
                }
            }
        } else {
            log.warning("Tag-file for file " + file + " was empty");
            map = null;
        }

        if(tagFile.exists()) {
            if(!tagFile.delete()) {
                log.warning("Could not delete file " + tagFile);
            }
        }

        return map;
    }

    private static SortedMap<String, SortedSet<String>> populateFromOthers(File file, Row row) {
        try (InputStream inStr = runOtherExtractTags(file)) {
            String ret = IOUtils.toString(inStr, StandardCharsets.UTF_8);
            if (StringUtils.isNotBlank(ret)) {
                SortedSet<String> langs = new TreeSet<>();

                Matcher matcher = PATTERN_FFPROBE_LANGUAGE.matcher(ret);
                while(matcher.find()) {
                    langs.add(matcher.group(1));
                }

                matcher = PATTERN_FFPROBE_LANG.matcher(ret);
                while(matcher.find()) {
                    langs.add(matcher.group(1));
                }

                // don't include "undefined"
                langs.remove("und");

                if(!langs.isEmpty()) {
                    Cell langCell = row.createCell(1);
                    langCell.setCellValue(ArrayUtils.toString(langs.toArray(), ",", "", ""));

                    final SortedMap<String, SortedSet<String>> map = new TreeMap<>();
                    map.put(MKVExtractXMLHandler.LANGUAGE, langs);
                    return map;
                }
            } else {
                log.warning("Return from ffprobe for file " + file + " was empty");
            }
        } catch (IOException e) {
            log.log(Level.WARNING, "Could not run ffprobe on file " + file, e);
        }

        return null;
    }

    private static InputStream runOtherExtractTags(File file) throws IOException {
        // ffprobe Zwei\ glorreiche\ Halunken\ \(1966\).mkv -show_entries stream=index:stream_tags=language -select_streams a -of compact=p=0:nk=1 2>&1 | grep LANGUAGE
        CommandLine cmdLine = new CommandLine("ffprobe");
        cmdLine.addArgument(file.getAbsolutePath(), false);
        cmdLine.addArgument("-show_entries");
        cmdLine.addArgument("stream=index:stream_tags=language");
        cmdLine.addArgument("-select_streams");
        cmdLine.addArgument("a");
        cmdLine.addArgument("-of");
        cmdLine.addArgument("compact=p=0:nk=1");

        return ExecutionHelper.getCommandResult(cmdLine, file.getParentFile(), 0, 120000);
    }

    private static InputStream runMKVExtractTags(File file, File tagFile) throws IOException {
        // mkvextract Zwei\ glorreiche\ Halunken\ \(1966\).mkv tags /tmp/tags.xml
        CommandLine cmdLine = new CommandLine("mkvextract");
        cmdLine.addArgument(file.getAbsolutePath(), false);
        cmdLine.addArgument("tags");
        cmdLine.addArgument(tagFile.getAbsolutePath());

        return ExecutionHelper.getCommandResult(cmdLine, file.getParentFile(), 0, 120000);
    }
}
