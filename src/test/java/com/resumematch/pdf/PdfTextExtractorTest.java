package com.resumematch.pdf;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PdfTextExtractorTest {

    private static final Path CURRICULO_FICTICIO = Path.of("docs/exemplos/curriculo-ficticio.pdf");

    private final PdfTextExtractor extractor = new PdfTextExtractor();

    @Test
    void extraiTextoDoCurriculoFicticio() {
        String text = extractor.extract(CURRICULO_FICTICIO.toFile());

        assertThat(text).contains("Desenvolvi uma API em Java", "Configurei o ambiente local com Docker");
    }

    @Test
    void recusaPdfSemTextoSuficiente(@TempDir Path tempDir) throws IOException {
        File quaseVazio = pdfContaining("oi", tempDir.resolve("quase-vazio.pdf"));

        assertThatThrownBy(() -> extractor.extract(quaseVazio))
                .isInstanceOf(PdfExtractionException.class)
                .hasMessageContaining("caracteres");
    }

    @Test
    void recusaPdfComPaginasDemais(@TempDir Path tempDir) throws IOException {
        Path target = tempDir.resolve("longo.pdf");
        try (PDDocument document = new PDDocument()) {
            for (int i = 0; i <= PdfTextExtractor.MAX_PAGES; i++) {
                document.addPage(new PDPage());
            }
            document.save(target.toFile());
        }

        assertThatThrownBy(() -> extractor.extract(target.toFile()))
                .isInstanceOf(PdfExtractionException.class)
                .hasMessageContaining("paginas");
    }

    private File pdfContaining(String content, Path target) throws IOException {
        try (PDDocument document = new PDDocument()) {
            PDPage page = new PDPage();
            document.addPage(page);
            try (PDPageContentStream stream = new PDPageContentStream(document, page)) {
                stream.beginText();
                stream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
                stream.newLineAtOffset(50, 700);
                stream.showText(content);
                stream.endText();
            }
            document.save(target.toFile());
        }
        return target.toFile();
    }
}
