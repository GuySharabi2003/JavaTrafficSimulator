package pdf;

import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Document.OutputSettings.Syntax;
import org.jsoup.helper.W3CDom;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Utility to render generated Javadoc HTML into a PDF file.
 */
public class JavadocToPdf {

    private static final Logger log = LoggerFactory.getLogger(JavadocToPdf.class);

    /**
     * Converts a Javadoc HTML file or a full Javadoc directory into a PDF.
     * When a directory is provided, all HTML pages are merged into a single
     * document.
     *
     * @param args args[0] = input HTML file or directory, args[1] = output PDF path
     * @throws Exception if conversion fails
     */
    public static void main(String[] args) throws Exception {
        if (args.length < 2) {
            log.error("Usage: JavadocToPdf <inputHtmlOrDir> <outputPdf>");
            System.exit(1);
        }

        Path inputPath = Paths.get(args[0]);
        Path pdfPath = Paths.get(args[1]);

        if (!Files.exists(inputPath)) {
            throw new IllegalArgumentException("Input not found: " + inputPath);
        }

        Path outputDir = pdfPath.toAbsolutePath().getParent();
        if (outputDir == null) {
            outputDir = Paths.get(".").toAbsolutePath();
        }
        Files.createDirectories(outputDir);

        String baseUri;
        String html;
        if (Files.isDirectory(inputPath)) {
            baseUri = inputPath.toUri().toString();
            html = buildCombinedHtml(inputPath, baseUri);
        } else {
            baseUri = inputPath.getParent().toUri().toString();
            html = Files.readString(inputPath);
        }

        Document jsoupDoc = Jsoup.parse(html, baseUri);
        jsoupDoc.outputSettings().syntax(Syntax.xml);
        org.w3c.dom.Document w3cDoc = new W3CDom().fromJsoup(jsoupDoc);

        Path tempPdf = Files.createTempFile(outputDir, pdfPath.getFileName().toString(), ".part");
        try (OutputStream out = Files.newOutputStream(tempPdf)) {
            PdfRendererBuilder builder = new PdfRendererBuilder();
            builder.withW3cDocument(w3cDoc, baseUri);
            builder.toStream(out);
            builder.run();
        } catch (Exception e) {
            Files.deleteIfExists(tempPdf);
            throw e;
        }

        try {
            Files.move(tempPdf, pdfPath, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (Exception e) {
            Files.move(tempPdf, pdfPath, StandardCopyOption.REPLACE_EXISTING);
        }

        log.info("PDF written to: {}", pdfPath);
    }

    /**
     * Combines all Javadoc HTML pages in a directory into a single HTML string.
     *
     * @param javadocDir directory containing Javadoc HTML files
     * @param baseUri    base URI for resolving relative links
     * @return combined HTML content
     * @throws Exception if reading files fails
     */
    private static String buildCombinedHtml(Path javadocDir, String baseUri) throws Exception {
        Document combined = Jsoup
                .parse("<html><head><meta charset=\"utf-8\"><title>Javadoc</title></head><body></body></html>");
        Path cssPath = javadocDir.resolve("stylesheet.css");
        if (Files.exists(cssPath)) {
            combined.head().appendElement("style").appendText(Files.readString(cssPath));
        }

        Set<String> excluded = new HashSet<>(Set.of(
                "index.html",
                "index-all.html",
                "help-doc.html",
                "overview-tree.html",
                "package-tree.html",
                "deprecated-list.html",
                "constant-values.html",
                "serialized-form.html",
                "allclasses-index.html",
                "allpackages-index.html",
                "overview-summary.html",
                "module-summary.html",
                "search.html"));

        List<Path> htmlFiles;
        try (Stream<Path> stream = Files.walk(javadocDir)) {
            htmlFiles = stream
                    .filter(p -> Files.isRegularFile(p) && p.toString().endsWith(".html"))
                    .filter(p -> !excluded.contains(p.getFileName().toString()))
                    .sorted(Comparator.comparing(Path::toString))
                    .collect(Collectors.toList());
        }

        List<Path> packageFiles = htmlFiles.stream()
                .filter(p -> p.getFileName().toString().equals("package-summary.html"))
                .sorted(Comparator.comparing(p -> p.getParent() != null ? p.getParent().toString() : ""))
                .collect(Collectors.toList());

        List<Path> classFiles = htmlFiles.stream()
                .filter(p -> !p.getFileName().toString().equals("package-summary.html"))
                .sorted(Comparator.comparing(Path::toString))
                .collect(Collectors.toList());

        List<Path> orderedFiles = new ArrayList<>();
        orderedFiles.addAll(packageFiles);
        orderedFiles.addAll(classFiles);

        var toc = combined.body().appendElement("section").addClass("javadoc-toc");
        toc.appendElement("h1").text("Table of Contents");
        var tocList = toc.appendElement("ol");

        int sectionIndex = 0;
        for (Path file : orderedFiles) {
            Document doc = Jsoup.parse(file.toFile(), "UTF-8", baseUri);
            String title = doc.title();
            var main = doc.selectFirst("main");
            if (main == null) {
                main = doc.selectFirst("div.contentContainer");
            }
            if (main == null) {
                main = doc.body();
            }
            if (main == null) {
                continue;
            }

            String anchor = "section-" + sectionIndex++;
            tocList.appendElement("li")
                    .appendElement("a")
                    .attr("href", "#" + anchor)
                    .text(title);

            var section = combined.body().appendElement("section")
                    .addClass("javadoc-section")
                    .attr("id", anchor);
            section.appendElement("h1").text(title);
            section.append(main.html());
        }

        combined.outputSettings().syntax(Syntax.xml);
        return combined.outerHtml();
    }
}
