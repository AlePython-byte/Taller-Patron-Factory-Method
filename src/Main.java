import javax.swing.*;
import java.awt.*;
import java.util.List;

public class Main extends JFrame {

    private final JTextArea outputArea = new JTextArea();

    public Main() {
        setTitle("Sistema de Procesamiento de Documentos");
        setSize(750, 500);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        JLabel titleLabel = new JLabel("Procesamiento de Documentos Empresariales", SwingConstants.CENTER);
        titleLabel.setFont(new Font("Arial", Font.BOLD, 20));

        JButton processButton = new JButton("Procesar lote");
        processButton.addActionListener(e -> processBatch());

        outputArea.setEditable(false);
        outputArea.setFont(new Font("Monospaced", Font.PLAIN, 13));

        JPanel topPanel = new JPanel(new BorderLayout());
        topPanel.add(titleLabel, BorderLayout.CENTER);
        topPanel.add(processButton, BorderLayout.SOUTH);

        add(topPanel, BorderLayout.NORTH);
        add(new JScrollPane(outputArea), BorderLayout.CENTER);
    }

    private void processBatch() {
        List<BusinessDocument> documents = List.of(
                new BusinessDocument("invoice_colombia.json", DocumentType.INVOICE, FileFormat.JSON, Country.COLOMBIA),
                new BusinessDocument("contract_chile.docx", DocumentType.CONTRACT, FileFormat.DOCX, Country.CHILE),
                new BusinessDocument("report_argentina.md", DocumentType.REPORT, FileFormat.MD, Country.ARGENTINA),
                new BusinessDocument("tax_mexico.csv", DocumentType.TAX, FileFormat.CSV, Country.MEXICO),
                new BusinessDocument("invoice_mexico.pdf", DocumentType.INVOICE, FileFormat.PDF, Country.MEXICO)
        );

        StringBuilder result = new StringBuilder();
        int ok = 0;
        int error = 0;

        for (BusinessDocument doc : documents) {
            try {
                DocumentFactory factory = DocumentFactory.getFactory(doc.country());
                DocumentProcessor processor = factory.createProcessor(doc.type());
                String message = processor.process(doc);

                result.append("[OK] ")
                        .append(doc.fileName())
                        .append(" | ")
                        .append(doc.country().label)
                        .append(" | ")
                        .append(doc.type().label)
                        .append(" | ")
                        .append(message)
                        .append("\n");

                ok++;
            } catch (Exception ex) {
                result.append("[ERROR] ")
                        .append(doc.fileName())
                        .append(" | ")
                        .append(doc.country().label)
                        .append(" | ")
                        .append(doc.type().label)
                        .append(" | ")
                        .append(ex.getMessage())
                        .append("\n");

                error++;
            }
        }

        result.append("\n=== Resumen del lote ===\n");
        result.append("Procesados correctamente: ").append(ok).append("\n");
        result.append("Con error: ").append(error);

        outputArea.setText(result.toString());
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new Main().setVisible(true));
    }
}

enum Country {
    COLOMBIA("Colombia"),
    MEXICO("México"),
    ARGENTINA("Argentina"),
    CHILE("Chile");

    final String label;

    Country(String label) {
        this.label = label;
    }
}

enum DocumentType {
    INVOICE("Factura Electrónica"),
    CONTRACT("Contrato Legal"),
    REPORT("Reporte Financiero"),
    CERTIFICATE("Certificado Digital"),
    TAX("Declaración Tributaria");

    final String label;

    DocumentType(String label) {
        this.label = label;
    }
}

enum FileFormat {
    PDF, DOCX, JSON, CSV, TXT, MD, XLSX
}

record BusinessDocument(String fileName, DocumentType type, FileFormat format, Country country) {}

interface DocumentProcessor {
    String process(BusinessDocument doc) throws Exception;
}

abstract class DocumentFactory {
    public abstract DocumentProcessor createProcessor(DocumentType type);

    public static DocumentFactory getFactory(Country country) {
        return switch (country) {
            case COLOMBIA -> new ColombiaFactory();
            case MEXICO -> new MexicoFactory();
            case ARGENTINA -> new ArgentinaFactory();
            case CHILE -> new ChileFactory();
        };
    }
}

class ColombiaFactory extends DocumentFactory {
    @Override
    public DocumentProcessor createProcessor(DocumentType type) {
        return new SimpleProcessor(Country.COLOMBIA, type);
    }
}

class MexicoFactory extends DocumentFactory {
    @Override
    public DocumentProcessor createProcessor(DocumentType type) {
        return new SimpleProcessor(Country.MEXICO, type);
    }
}

class ArgentinaFactory extends DocumentFactory {
    @Override
    public DocumentProcessor createProcessor(DocumentType type) {
        return new SimpleProcessor(Country.ARGENTINA, type);
    }
}

class ChileFactory extends DocumentFactory {
    @Override
    public DocumentProcessor createProcessor(DocumentType type) {
        return new SimpleProcessor(Country.CHILE, type);
    }
}

class SimpleProcessor implements DocumentProcessor {

    private final Country country;
    private final DocumentType type;

    public SimpleProcessor(Country country, DocumentType type) {
        this.country = country;
        this.type = type;
    }

    @Override
    public String process(BusinessDocument doc) throws Exception {
        validateFormat(doc);
        validateCountryRule(doc);
        return "Documento procesado correctamente bajo reglas de " + country.label;
    }

    private void validateFormat(BusinessDocument doc) throws Exception {
        switch (type) {
            case INVOICE -> {
                if (!(doc.format() == FileFormat.JSON || doc.format() == FileFormat.PDF || doc.format() == FileFormat.CSV)) {
                    throw new Exception("Formato no válido para factura electrónica");
                }
            }
            case CONTRACT -> {
                if (!(doc.format() == FileFormat.PDF || doc.format() == FileFormat.DOCX || doc.format() == FileFormat.TXT)) {
                    throw new Exception("Formato no válido para contrato legal");
                }
            }
            case REPORT -> {
                if (!(doc.format() == FileFormat.PDF || doc.format() == FileFormat.XLSX || doc.format() == FileFormat.CSV || doc.format() == FileFormat.MD)) {
                    throw new Exception("Formato no válido para reporte financiero");
                }
            }
            case CERTIFICATE -> {
                if (!(doc.format() == FileFormat.PDF || doc.format() == FileFormat.JSON || doc.format() == FileFormat.TXT)) {
                    throw new Exception("Formato no válido para certificado digital");
                }
            }
            case TAX -> {
                if (!(doc.format() == FileFormat.PDF || doc.format() == FileFormat.XLSX || doc.format() == FileFormat.CSV || doc.format() == FileFormat.JSON || doc.format() == FileFormat.TXT)) {
                    throw new Exception("Formato no válido para declaración tributaria");
                }
            }
        }
    }

    private void validateCountryRule(BusinessDocument doc) throws Exception {
        if (country == Country.MEXICO && type == DocumentType.INVOICE && doc.format() != FileFormat.JSON) {
            throw new Exception("En México la factura electrónica debe procesarse en formato json");
        }

        if (country == Country.COLOMBIA && type == DocumentType.TAX && doc.format() == FileFormat.TXT) {
            throw new Exception("En Colombia la declaración tributaria no puede procesarse en formato txt");
        }

        if (country == Country.ARGENTINA && type == DocumentType.REPORT && doc.format() == FileFormat.MD) {
            throw new Exception("En Argentina el reporte financiero no puede procesarse en formato md");
        }

        if (country == Country.CHILE && type == DocumentType.CONTRACT &&
                !(doc.format() == FileFormat.PDF || doc.format() == FileFormat.DOCX)) {
            throw new Exception("En Chile el contrato legal solo puede procesarse en pdf o docx");
        }
    }
}