package dev.didier.course.cloud.springboot._3springapi.app.services.impl;

import dev.didier.course.cloud.springboot._3springapi.app.dto.CustomerDto;
import dev.didier.course.cloud.springboot._3springapi.app.services.CustomerExportService;
import dev.didier.course.cloud.springboot._3springapi.app.services.CustomerService;
import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.openpdf.text.Document;
import org.openpdf.text.Element;
import org.openpdf.text.Font;
import org.openpdf.text.PageSize;
import org.openpdf.text.Paragraph;
import org.openpdf.text.Phrase;
import org.openpdf.text.Rectangle;
import org.openpdf.text.pdf.PdfPCell;
import org.openpdf.text.pdf.PdfPTable;
import org.openpdf.text.pdf.PdfWriter;
import org.springframework.stereotype.Service;

@Service
public class CustomerExportServiceImpl implements CustomerExportService {

    private static final char SEPARATOR = ';';
    private static final String LINE_END = "\r\n";
    private static final byte[] UTF8_BOM = {(byte) 0xEF, (byte) 0xBB, (byte) 0xBF};
    private static final Pattern PHONE_LIKE = Pattern.compile("[+-][0-9 ()\\-]*");
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private static final Color PRIMARY = new Color(30, 64, 175);
    private static final Color PRIMARY_LIGHT = new Color(219, 234, 254);
    private static final Color ROW_ALT = new Color(248, 250, 252);
    private static final Color BORDER = new Color(226, 232, 240);
    private static final Color TEXT_MUTED = new Color(100, 116, 139);
    private static final Color TEXT = new Color(15, 23, 42);

    private final CustomerService customerService;

    public CustomerExportServiceImpl(CustomerService customerService) {
        this.customerService = customerService;
    }

    // ---------- CSV ----------

    @Override
    public byte[] exportAllToCsv() {
        StringBuilder csv = new StringBuilder();
        appendRow(csv, "ID", "Nombre", "Apellido", "Email", "Teléfono", "Dirección");
        List<CustomerDto> customers = customerService.findAll().stream()
                .sorted(Comparator.comparing(CustomerDto::id))
                .toList();
        for (CustomerDto c : customers) {
            appendRow(csv, String.valueOf(c.id()), c.firstName(), c.lastName(),
                    c.email(), c.phone(), c.address());
        }
        byte[] body = csv.toString().getBytes(StandardCharsets.UTF_8);
        // El BOM hace que Excel abra el archivo como UTF-8 y muestre bien las tildes.
        byte[] result = new byte[UTF8_BOM.length + body.length];
        System.arraycopy(UTF8_BOM, 0, result, 0, UTF8_BOM.length);
        System.arraycopy(body, 0, result, UTF8_BOM.length, body.length);
        return result;
    }

    private void appendRow(StringBuilder csv, String... values) {
        csv.append(Stream.of(values).map(this::escapeCsv)
                .collect(Collectors.joining(String.valueOf(SEPARATOR))));
        csv.append(LINE_END);
    }

    private String escapeCsv(String value) {
        if (value == null) {
            return "";
        }
        String result = value;
        // Evita que Excel interprete el valor como una fórmula (CSV injection).
        if (startsWithFormulaChar(result)) {
            result = "'" + result;
        }
        if (result.indexOf(SEPARATOR) >= 0 || result.contains("\"")
                || result.contains("\n") || result.contains("\r")) {
            result = "\"" + result.replace("\"", "\"\"") + "\"";
        }
        return result;
    }

    private boolean startsWithFormulaChar(String value) {
        if (value.isEmpty()) {
            return false;
        }
        char first = value.charAt(0);
        if (first == '=' || first == '@' || first == '\t' || first == '\r') {
            return true;
        }
        // "+57 300..." o "-1" son datos normales; "+SUMA(...)" no.
        return (first == '+' || first == '-') && !PHONE_LIKE.matcher(value).matches();
    }

    // ---------- PDF ----------

    @Override
    public byte[] exportToPdf(Long id) {
        CustomerDto customer = customerService.findById(id);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document document = new Document(PageSize.A4, 48, 48, 48, 48);
        PdfWriter.getInstance(document, out);
        document.addTitle("Ficha de cliente #" + customer.id());
        document.open();

        document.add(header());
        document.add(nameBlock(customer));
        document.add(detailTable(customer));
        document.add(footer());

        document.close();
        return out.toByteArray();
    }

    private PdfPTable header() {
        PdfPTable table = new PdfPTable(2);
        table.setWidthPercentage(100);
        table.setWidths(new float[] {3, 2});

        PdfPCell title = new PdfPCell(new Phrase("Ficha de cliente", font(20, Font.BOLD, Color.WHITE)));
        PdfPCell date = new PdfPCell(new Phrase("Generado el " + LocalDateTime.now().format(DATE_FORMAT),
                font(9, Font.NORMAL, PRIMARY_LIGHT)));
        date.setHorizontalAlignment(Element.ALIGN_RIGHT);
        for (PdfPCell cell : List.of(title, date)) {
            cell.setBackgroundColor(PRIMARY);
            // Borde del mismo color que el fondo para que no se vea la unión entre celdas.
            cell.setBorder(Rectangle.BOX);
            cell.setBorderColor(PRIMARY);
            cell.setPadding(16);
            cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
            table.addCell(cell);
        }
        table.setSpacingAfter(24);
        return table;
    }

    private Paragraph nameBlock(CustomerDto c) {
        Paragraph block = new Paragraph();
        block.add(new Phrase(c.firstName() + " " + c.lastName() + "\n", font(18, Font.BOLD, TEXT)));
        block.add(new Phrase("Cliente #" + c.id(), font(10, Font.NORMAL, TEXT_MUTED)));
        block.setSpacingAfter(18);
        return block;
    }

    private PdfPTable detailTable(CustomerDto c) {
        PdfPTable table = new PdfPTable(2);
        table.setWidthPercentage(100);
        table.setWidths(new float[] {1, 3});

        String[][] rows = {
                {"ID", String.valueOf(c.id())},
                {"Nombre", c.firstName()},
                {"Apellido", c.lastName()},
                {"Email", c.email()},
                {"Teléfono", c.phone()},
                {"Dirección", c.address()}
        };
        for (int i = 0; i < rows.length; i++) {
            Color background = i % 2 == 0 ? Color.WHITE : ROW_ALT;
            table.addCell(detailCell(rows[i][0], font(10, Font.BOLD, TEXT_MUTED), background));
            String value = rows[i][1] == null || rows[i][1].isBlank() ? "—" : rows[i][1];
            table.addCell(detailCell(value, font(11, Font.NORMAL, TEXT), background));
        }
        table.setSpacingAfter(30);
        return table;
    }

    private PdfPCell detailCell(String text, Font font, Color background) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setBackgroundColor(background);
        cell.setBorder(Rectangle.BOTTOM);
        cell.setBorderColor(BORDER);
        cell.setPaddingTop(10);
        cell.setPaddingBottom(10);
        cell.setPaddingLeft(12);
        cell.setPaddingRight(12);
        return cell;
    }

    private Paragraph footer() {
        Paragraph footer = new Paragraph("Documento generado automáticamente por la API de clientes.",
                font(8, Font.ITALIC, TEXT_MUTED));
        footer.setAlignment(Element.ALIGN_CENTER);
        return footer;
    }

    private Font font(float size, int style, Color color) {
        return new Font(Font.HELVETICA, size, style, color);
    }
}
