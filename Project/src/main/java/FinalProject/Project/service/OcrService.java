package FinalProject.Project.service;

import net.sourceforge.tess4j.ITesseract;
import net.sourceforge.tess4j.Tesseract;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.apache.pdfbox.text.PDFTextStripper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;

@Service
public class OcrService {

    private static final Logger log = LoggerFactory.getLogger(OcrService.class);

    @Value("${tess4j.tesseract.path:}")
    private String tesseractPath;

    @Value("${tess4j.langs:eng}")
    private String langs;

    public String extractTextFromPdf(File pdfFile) throws Exception {
        log.debug(">>> Starting text extraction for file: {}", pdfFile.getAbsolutePath());

        try (PDDocument document = Loader.loadPDF(pdfFile)) {
            int totalPages = document.getNumberOfPages();
            log.debug("PDF loaded successfully. Total pages: {}", totalPages);
            log.debug("Document info: {}", document.getDocumentInformation());

            String text = "";
            try {
                PDFTextStripper stripper = new PDFTextStripper();
                // Optional: set page range if you want per-page logs
                text = stripper.getText(document).trim();
                log.debug("PDFTextStripper extracted [{}] characters ({} KB)",
                        text.length(), text.length() / 1024.0);
                if (log.isTraceEnabled()) {
                    log.trace("==== Raw text from PDF ====\n{}\n============================", text);
                }
            } catch (Exception e) {
                log.error("PDFBox text extraction failed: {}", e.getMessage(), e);
            }

            // if text seems OK, return
            if (text.length() > 50) {
                log.debug("Returning text directly (no OCR needed).");
                return text;
            }

            // --------------------------------------------------
            // Fallback to OCR
            // --------------------------------------------------
            log.warn("Extracted text is too small ({} chars). Falling back to OCR.", text.length());
            PDFRenderer renderer = new PDFRenderer(document);
            StringBuilder sb = new StringBuilder();
            ITesseract tesseract = new Tesseract();

            if (tesseractPath != null && !tesseractPath.isBlank()) {
                log.debug("Using custom Tesseract datapath: {}", tesseractPath);
                tesseract.setDatapath(tesseractPath);
            }
            tesseract.setLanguage(langs);
            log.debug("Using Tesseract language(s): {}", langs);

            for (int i = 0; i < totalPages; i++) {
                File tmp = null;
                try {
                    log.debug("Rendering page {} at 300 DPI…", i + 1);
                    BufferedImage img = renderer.renderImageWithDPI(i, 300);
                    tmp = Files.createTempFile("ocr-page-" + i, ".png").toFile();
                    ImageIO.write(img, "png", tmp);
                    log.debug("Temp image created for OCR: {}", tmp.getAbsolutePath());

                    String ocrResult = tesseract.doOCR(tmp);
                    log.debug("OCR page {} -> {} characters", i + 1,
                            (ocrResult != null ? ocrResult.length() : 0));
                    if (log.isTraceEnabled()) {
                        log.trace("==== OCR text for page {} ====\n{}\n==============================",
                                i + 1, ocrResult);
                    }
                    sb.append(ocrResult).append(System.lineSeparator());
                } catch (Exception e) {
                    log.error("OCR failed for page {}: {}", i + 1, e.getMessage(), e);
                } finally {
                    if (tmp != null && tmp.exists() && !tmp.delete()) {
                        log.warn("Could not delete temp image: {}", tmp.getAbsolutePath());
                    }
                }
            }

            String result = sb.toString().trim();
            log.debug("OCR completed. Total text length: {} characters", result.length());
            return result;

        } catch (Exception ex) {
            log.error("Fatal error during text/OCR extraction: {}", ex.getMessage(), ex);
            throw ex;
        }
    }

}

