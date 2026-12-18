package com.resumematch.pdf;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.io.MemoryUsageSetting;
import org.apache.pdfbox.io.RandomAccessReadBuffer;
import org.apache.pdfbox.pdmodel.PDDocument;

/**
 * Extrai o texto do curriculo e confere se ha texto que uma pessoa nao ve.
 *
 * Texto em modo invisivel ou transparente fica fora da analise: e o jeito de
 * esconder palavras-chave num PDF. A excecao e o PDF escaneado com camada de
 * texto (OCR), em que quase todo o texto e invisivel por cima da imagem; ali
 * nada e tirado. Texto branco, minusculo ou fora da pagina entra na analise e
 * so gera aviso, porque pode ser legitimo.
 *
 * O upload vem de fora, entao a leitura tem teto: o PDFBox so pode usar
 * {@link #MAX_MEMORY_BYTES} de memoria para os streams descompactados (um PDF
 * de poucos KB pode inflar para GB) e o curriculo pode ter no maximo
 * {@link #MAX_PAGES} paginas. Passou disso, a analise para com erro.
 */
public class PdfTextExtractor {

    static final int MIN_CHARS = 200;

    /** Fracao de texto invisivel a partir da qual o PDF e tratado como escaneado. */
    static final double SCANNED_LAYER = 0.9;

    /** Curriculo tem poucas paginas; mais que isso nao e curriculo. */
    static final int MAX_PAGES = 10;

    /** Teto de memoria para o PDFBox guardar streams durante a leitura. */
    static final long MAX_MEMORY_BYTES = 64L * 1024 * 1024;

    public String extract(File file) {
        try (PDDocument document = Loader.loadPDF(file, limitedMemory())) {
            return read(document, file.getName()).text();
        } catch (IOException e) {
            throw new PdfExtractionException("Nao foi possivel abrir o PDF: " + file.getName(), e);
        }
    }

    public String extract(InputStream input, String origin) {
        return extractChecked(input, origin).text();
    }

    public PdfText extractChecked(InputStream input, String origin) {
        try (PDDocument document = Loader.loadPDF(new RandomAccessReadBuffer(input), limitedMemory())) {
            return read(document, origin);
        } catch (IOException e) {
            throw new PdfExtractionException("Nao foi possivel abrir o PDF: " + origin, e);
        }
    }

    private static org.apache.pdfbox.io.RandomAccessStreamCache.StreamCacheCreateFunction limitedMemory() {
        return MemoryUsageSetting.setupMainMemoryOnly(MAX_MEMORY_BYTES).streamCache;
    }

    private PdfText read(PDDocument document, String origin) throws IOException {
        int pages = document.getNumberOfPages();
        if (pages > MAX_PAGES) {
            throw new PdfExtractionException(
                    origin + " tem " + pages + " paginas, o maximo aceito e " + MAX_PAGES + ".");
        }
        VisibilityTextStripper all = new VisibilityTextStripper(false);
        String text = all.getText(document).strip();
        int total = all.visibleChars() + all.invisibleChars();
        boolean scanned = total > 0 && all.invisibleChars() >= SCANNED_LAYER * total;

        HiddenTextReport report = all.report(scanned);
        if (all.invisibleChars() > 0 && !scanned) {
            text = new VisibilityTextStripper(true).getText(document).strip();
        }
        if (text.length() < MIN_CHARS) {
            throw new PdfExtractionException(
                    "Texto extraido de " + origin + " tem apenas " + text.length()
                            + " caracteres, minimo esperado e " + MIN_CHARS
                            + ". O arquivo pode ser digitalizado ou conter apenas imagens."
                            + " A analise foi interrompida para nao gerar um score falso.");
        }
        return new PdfText(text, report);
    }
}
