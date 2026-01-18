package pdf;

import com.vladsch.flexmark.ast.*;
import com.vladsch.flexmark.ext.gfm.strikethrough.Strikethrough;
import com.vladsch.flexmark.parser.Parser;
import com.vladsch.flexmark.util.ast.Node;
import com.vladsch.flexmark.util.data.MutableDataSet;
import org.apache.fop.apps.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.xml.transform.Result;
import javax.xml.transform.Source;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.TransformerFactoryConfigurationError;
import javax.xml.transform.sax.SAXResult;
import javax.xml.transform.stream.StreamSource;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * Converts Markdown text to PDF.
 * <p>
 * This class provides a small, self-contained pipeline that parses Markdown
 * (Flexmark), renders a restricted subset of XSL-FO and uses Apache FOP to
 * produce a PDF file. The renderer targets common Markdown constructs such
 * as headings, paragraphs, emphasis/strong, inline code, fenced and indented
 * code blocks, block quotes, lists, horizontal rules and links.
 */
public class MarkdownToPdfFop {

    private static final Logger log = LoggerFactory.getLogger(MarkdownToPdfFop.class);

    private final Parser parser;
    private final FopFactory fopFactory;

    public MarkdownToPdfFop() {
        try {
            MutableDataSet options = new MutableDataSet();
            // Parser configuration: enable extensions when required. Keep the
            // default configuration minimal for typical Markdown input.
            // Example: options.set(Parser.EXTENSIONS,
            // List.of(StrikethroughExtension.create()));
            this.parser = Parser.builder(options).build();

            // Initialize the FOP factory with the default configuration. To
            // customize fonts, hyphenation or other options provide a fop.xconf
            // file and load it here instead.
            this.fopFactory = FopFactory.newInstance(new File(".").toURI());
        } catch (Exception e) {
            throw new IllegalStateException("Failed to initialize FOP/Markdown parser", e);
        }
    }

    /**
     * Generate a PDF file from the provided Markdown content.
     * <p>
     * This method parses the Markdown input, renders an XSL-FO document from
     * the AST and invokes Apache FOP to convert the FO document to PDF. If
     * {@code markdown} is {@code null} it will be treated as an empty string.
     *
     * @param markdown  Markdown content to convert (null treated as empty)
     * @param outputPdf path to the target PDF file
     * @throws Exception on I/O or FOP transformation errors
     */
    public void generatePdf(String markdown, Path outputPdf) throws Exception {
        if (markdown == null)
            markdown = "";
        Path outputDir = outputPdf.toAbsolutePath().getParent();
        if (outputDir == null) {
            outputDir = Path.of(".").toAbsolutePath();
        }
        Files.createDirectories(outputDir);

        Node document = parser.parse(markdown);
        String foXml = renderFo(document);

        // FO -> PDF via FOP
        Path tempPdf = Files.createTempFile(outputDir, outputPdf.getFileName().toString(), ".part");
        try (OutputStream out = Files.newOutputStream(tempPdf);
                InputStream foIn = new ByteArrayInputStream(foXml.getBytes(StandardCharsets.UTF_8))) {

            FOUserAgent userAgent = fopFactory.newFOUserAgent();
            Fop fop = fopFactory.newFop(MimeConstants.MIME_PDF, userAgent, out);

            TransformerFactory transformerFactory;
            try {
                System.clearProperty("javax.xml.transform.TransformerFactory");
                transformerFactory = TransformerFactory.newInstance();
            } catch (TransformerFactoryConfigurationError ex) {
                System.setProperty("javax.xml.transform.TransformerFactory",
                        "org.apache.xalan.processor.TransformerFactoryImpl");
                transformerFactory = TransformerFactory.newInstance();
            }
            Transformer transformer = transformerFactory.newTransformer(); // identity transformer

            Source src = new StreamSource(foIn);
            Result res = new SAXResult(fop.getDefaultHandler());
            transformer.transform(src, res);
        } catch (Throwable e) {
            Files.deleteIfExists(tempPdf);
            throw e;
        }

        try {
            Files.move(tempPdf, outputPdf, StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE);
        } catch (Exception e) {
            Files.move(tempPdf, outputPdf, StandardCopyOption.REPLACE_EXISTING);
        }

        validatePdf(outputPdf);
    }

    private static void validatePdf(Path outputPdf) throws IOException {
        if (!Files.exists(outputPdf)) {
            throw new IOException("PDF export failed: output not found");
        }
        long size = Files.size(outputPdf);
        if (size < 8) {
            Files.deleteIfExists(outputPdf);
            throw new IOException("PDF export failed: output too small");
        }

        byte[] header = new byte[5];
        try (InputStream in = Files.newInputStream(outputPdf)) {
            if (in.read(header) != header.length) {
                Files.deleteIfExists(outputPdf);
                throw new IOException("PDF export failed: invalid header");
            }
        }
        String headerStr = new String(header, StandardCharsets.US_ASCII);
        if (!headerStr.startsWith("%PDF-")) {
            Files.deleteIfExists(outputPdf);
            throw new IOException("PDF export failed: invalid PDF header");
        }

        int tailLen = (int) Math.min(8, size);
        byte[] tail = new byte[tailLen];
        try (InputStream in = Files.newInputStream(outputPdf)) {
            long skipped = in.skip(size - tailLen);
            while (skipped < size - tailLen) {
                long extra = in.skip((size - tailLen) - skipped);
                if (extra <= 0)
                    break;
                skipped += extra;
            }
            if (in.read(tail) != tailLen) {
                Files.deleteIfExists(outputPdf);
                throw new IOException("PDF export failed: invalid EOF");
            }
        }
        String tailStr = new String(tail, StandardCharsets.US_ASCII);
        if (!tailStr.contains("%%EOF")) {
            Files.deleteIfExists(outputPdf);
            throw new IOException("PDF export failed: missing EOF marker");
        }
    }

    /**
     * Convenience overload accepting an output path as {@link String}.
     *
     * @param markdown      Markdown content to convert
     * @param outputPdfPath output path for the generated PDF
     * @throws Exception on failure to write or on FOP errors
     */
    public void generatePdf(String markdown, String outputPdfPath) throws Exception {
        generatePdf(markdown, Path.of(outputPdfPath));
    }

    /**
     * Render an XSL-FO document (as {@link String}) from the parsed Markdown AST.
     *
     * @param doc parsed Markdown root node
     * @return serialized XSL-FO document
     */
    private String renderFo(Node doc) {
        StringBuilder sb = new StringBuilder(16_384);

        // Basic XSL-FO skeleton
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n")
                .append("<fo:root xmlns:fo=\"http://www.w3.org/1999/XSL/Format\">\n")
                .append("  <fo:layout-master-set>\n")
                .append("    <fo:simple-page-master master-name=\"A4\"\n")
                .append("        page-width=\"210mm\" page-height=\"297mm\"\n")
                .append("        margin-top=\"15mm\" margin-bottom=\"15mm\" margin-left=\"18mm\" margin-right=\"18mm\">\n")
                .append("      <fo:region-body margin-top=\"8mm\"/>\n")
                .append("    </fo:simple-page-master>\n")
                .append("  </fo:layout-master-set>\n")
                .append("  <fo:page-sequence master-reference=\"A4\">\n")
                .append("    <fo:flow flow-name=\"xsl-region-body\" font-family=\"serif\" font-size=\"11pt\" line-height=\"1.35\">\n");

        FoRenderer r = new FoRenderer(sb);
        r.renderChildren(doc);

        sb.append("    </fo:flow>\n")
                .append("  </fo:page-sequence>\n")
                .append("</fo:root>\n");

        return sb.toString();
    }

    /**
     * Internal renderer converting a Markdown AST to a minimal XSL-FO
     * representation. This renderer implements only a subset of FO features
     * sufficient for basic document layout.
     */
    private static class FoRenderer {
        private final StringBuilder sb;

        FoRenderer(StringBuilder sb) {
            this.sb = sb;
        }

        void renderChildren(Node parent) {
            Node n = parent.getFirstChild();
            while (n != null) {
                render(n);
                n = n.getNext();
            }
        }

        void render(Node node) {
            if (node instanceof Heading h) {
                renderHeading(h);
            } else if (node instanceof Paragraph p) {
                renderParagraph(p);
            } else if (node instanceof BlockQuote bq) {
                renderBlockQuote(bq);
            } else if (node instanceof BulletList bl) {
                renderBulletList(bl);
            } else if (node instanceof OrderedList ol) {
                renderOrderedList(ol);
            } else if (node instanceof FencedCodeBlock fcb) {
                renderCodeBlock(fcb.getContentChars().toString());
            } else if (node instanceof IndentedCodeBlock icb) {
                renderCodeBlock(icb.getContentChars().toString());
            } else if (node instanceof ThematicBreak) {
                renderHorizontalRule();
            } else if (node instanceof HtmlBlock) {
                // ignore HTML blocks (could be rendered as plain text if desired)
            } else if (node instanceof SoftLineBreak) {
                sb.append("\n");
            } else if (node instanceof HardLineBreak) {
                sb.append("<fo:block/>");
            } else if (node instanceof Text t) {
                sb.append(escapeXml(t.getChars().toString()));
            } else if (node instanceof Emphasis em) {
                sb.append("<fo:inline font-style=\"italic\">");
                renderChildren(em);
                sb.append("</fo:inline>");
            } else if (node instanceof StrongEmphasis se) {
                sb.append("<fo:inline font-weight=\"bold\">");
                renderChildren(se);
                sb.append("</fo:inline>");
            } else if (node instanceof Code code) {
                sb.append("<fo:inline font-family=\"monospace\" background-color=\"#f4f4f4\">")
                        .append(escapeXml(code.getText().toString()))
                        .append("</fo:inline>");
            } else if (node instanceof Strikethrough st) {
                sb.append("<fo:inline text-decoration=\"line-through\">");
                renderChildren(st);
                sb.append("</fo:inline>");
            } else if (node instanceof Link link) {
                renderLink(link);
            } else if (node instanceof Image img) {
                renderImageAsTextFallback(img);
            } else if (node instanceof ListItem li) {
                // handled by the list renderers; render children directly
                renderChildren(li);
            } else {
                // Fallback: unknown nodes -> render children
                renderChildren(node);
            }
        }

        /**
         * Renders a Markdown heading to XSL-FO.
         *
         * @param h heading node
         */
        private void renderHeading(Heading h) {
            int level = Math.max(1, Math.min(6, h.getLevel()));
            String size;
            String spaceBefore;
            String spaceAfter;

            switch (level) {
                case 1 -> {
                    size = "20pt";
                    spaceBefore = "10pt";
                    spaceAfter = "6pt";
                }
                case 2 -> {
                    size = "16pt";
                    spaceBefore = "10pt";
                    spaceAfter = "6pt";
                }
                case 3 -> {
                    size = "14pt";
                    spaceBefore = "8pt";
                    spaceAfter = "5pt";
                }
                case 4 -> {
                    size = "12.5pt";
                    spaceBefore = "8pt";
                    spaceAfter = "4pt";
                }
                default -> {
                    size = "11.5pt";
                    spaceBefore = "6pt";
                    spaceAfter = "4pt";
                }
            }

            sb.append("<fo:block font-size=\"").append(size).append("\" font-weight=\"bold\" ")
                    .append("space-before=\"").append(spaceBefore).append("\" space-after=\"").append(spaceAfter)
                    .append("\">");
            renderChildren(h);
            sb.append("</fo:block>\n");
        }

        /**
         * Renders a paragraph block.
         *
         * @param p paragraph node
         */
        private void renderParagraph(Paragraph p) {
            sb.append("<fo:block space-before=\"3pt\" space-after=\"6pt\">");
            renderChildren(p);
            sb.append("</fo:block>\n");
        }

        /**
         * Renders a block quote with a left border.
         *
         * @param bq block quote node
         */
        private void renderBlockQuote(BlockQuote bq) {
            sb.append("<fo:block space-before=\"6pt\" space-after=\"6pt\" ")
                    .append("border-left=\"2pt solid #cccccc\" padding-left=\"8pt\" color=\"#444444\">");
            renderChildren(bq);
            sb.append("</fo:block>\n");
        }

        /**
         * Renders a bullet list.
         *
         * @param bl bullet list node
         */
        private void renderBulletList(BulletList bl) {
            sb.append("<fo:list-block provisional-distance-between-starts=\"14pt\" ")
                    .append("provisional-label-separation=\"6pt\" space-before=\"4pt\" space-after=\"6pt\">\n");
            Node n = bl.getFirstChild();
            while (n != null) {
                if (n instanceof ListItem li)
                    renderListItem("•", li);
                n = n.getNext();
            }
            sb.append("</fo:list-block>\n");
        }

        /**
         * Renders an ordered list.
         *
         * @param ol ordered list node
         */
        private void renderOrderedList(OrderedList ol) {
            int start = ol.getStartNumber();
            sb.append("<fo:list-block provisional-distance-between-starts=\"18pt\" ")
                    .append("provisional-label-separation=\"6pt\" space-before=\"4pt\" space-after=\"6pt\">\n");
            int i = 0;
            Node n = ol.getFirstChild();
            while (n != null) {
                if (n instanceof ListItem li) {
                    String label = (start + i) + ".";
                    renderListItem(label, li);
                    i++;
                }
                n = n.getNext();
            }
            sb.append("</fo:list-block>\n");
        }

        /**
         * Renders a single list item with the provided label.
         *
         * @param label list item label text
         * @param li    list item node
         */
        private void renderListItem(String label, ListItem li) {
            sb.append("  <fo:list-item>\n")
                    .append("    <fo:list-item-label end-indent=\"label-end()\">\n")
                    .append("      <fo:block>").append(escapeXml(label)).append("</fo:block>\n")
                    .append("    </fo:list-item-label>\n")
                    .append("    <fo:list-item-body start-indent=\"body-start()\">\n")
                    .append("      <fo:block>");

            // ListItem often contains Paragraph children; render children directly
            renderChildren(li);

            sb.append("</fo:block>\n")
                    .append("    </fo:list-item-body>\n")
                    .append("  </fo:list-item>\n");
        }

        /**
         * Renders a code block using monospace styling.
         *
         * @param code raw code text
         */
        private void renderCodeBlock(String code) {
            sb.append("<fo:block space-before=\"6pt\" space-after=\"8pt\" ")
                    .append("font-family=\"monospace\" font-size=\"9.5pt\" ")
                    .append("background-color=\"#f4f4f4\" padding=\"6pt\" ")
                    .append("border=\"0.5pt solid #dddddd\" ")
                    .append("white-space-collapse=\"false\" linefeed-treatment=\"preserve\" ")
                    .append("wrap-option=\"wrap\">")
                    .append(escapeXml(code))
                    .append("</fo:block>\n");
        }

        /**
         * Renders a horizontal rule separator.
         */
        private void renderHorizontalRule() {
            sb.append("<fo:block space-before=\"8pt\" space-after=\"8pt\">")
                    .append("<fo:leader leader-length=\"100%\" rule-thickness=\"0.5pt\" rule-style=\"solid\" color=\"#cccccc\"/>")
                    .append("</fo:block>\n");
        }

        /**
         * Renders a hyperlink.
         *
         * @param link link node
         */
        private void renderLink(Link link) {
            String url = link.getUrl().toString();
            // Basic external-link
            sb.append("<fo:basic-link external-destination=\"url('")
                    .append(escapeXml(url))
                    .append("')\" color=\"#0645ad\" text-decoration=\"underline\">");
            renderChildren(link);
            sb.append("</fo:basic-link>");
        }

        /**
         * Renders an image as a text fallback containing alt text and URL.
         *
         * @param img image node
         */
        private void renderImageAsTextFallback(Image img) {
            String alt = img.getText().toString();
            String url = img.getUrl().toString();
            if (url != null && !url.isBlank()) {
                sb.append("<fo:block space-before=\"6pt\" space-after=\"6pt\">")
                        .append("<fo:external-graphic src=\"url('")
                        .append(escapeXml(url))
                        .append("')\" content-width=\"scale-to-fit\" width=\"100%\"/>")
                        .append("</fo:block>");
                return;
            }
            sb.append("<fo:inline font-style=\"italic\">[Image: ")
                    .append(escapeXml(alt.isBlank() ? "image" : alt))
                    .append("]</fo:inline>");
        }

        /**
         * Escapes XML special characters in a string.
         *
         * @param s input string
         * @return escaped XML string
         */
        private static String escapeXml(String s) {
            if (s == null || s.isEmpty())
                return "";
            StringBuilder out = new StringBuilder(s.length() + 16);
            for (int i = 0; i < s.length(); i++) {
                char c = s.charAt(i);
                switch (c) {
                    case '&' -> out.append("&amp;");
                    case '<' -> out.append("&lt;");
                    case '>' -> out.append("&gt;");
                    case '"' -> out.append("&quot;");
                    case '\'' -> out.append("&apos;");
                    default -> out.append(c);
                }
            }
            return out.toString();
        }
    }

    /**
     * Generates a PDF file from Markdown input.
     *
     * @param markdown      markdown content
     * @param outputPdfPath output PDF path
     * @throws Exception if rendering fails
     */
    public static void createPdf(String markdown, String outputPdfPath) throws Exception {
        new MarkdownToPdfFop().generatePdf(markdown, outputPdfPath);
    }

    /**
     * Small demo entrypoint for manual testing.
     *
     * @param args CLI args (unused)
     * @throws Exception if rendering fails
     */
    public static void main(String[] args) throws Exception {
        String md = """
                # Title
                """;

        createPdf(md, "out/example.pdf");
        log.info("PDF written to out/example.pdf");
    }
}
