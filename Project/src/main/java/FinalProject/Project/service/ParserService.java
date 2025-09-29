package FinalProject.Project.service;

import FinalProject.Project.model.DocumentRecord;
import FinalProject.Project.model.Item;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.File;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class ParserService {

    private static final Logger log = LoggerFactory.getLogger(ParserService.class);

    private final List<DateTimeFormatter> dateFormats = List.of(
            DateTimeFormatter.ofPattern("d-MMM-yy", Locale.ENGLISH),
            DateTimeFormatter.ofPattern("d-MMM-uuuu", Locale.ENGLISH),
            DateTimeFormatter.ofPattern("dd-MMM-uuuu", Locale.ENGLISH),
            DateTimeFormatter.ofPattern("dd-MM-yyyy")
    );

    // ---- PDF Text Extraction ----
    public String extractTextFromPdf(File pdfFile) throws Exception {
        try (PDDocument document = Loader.loadPDF(pdfFile)) {
            PDFTextStripper stripper = new PDFTextStripper();
            stripper.setSortByPosition(true);   // respect visual order
            stripper.setLineSeparator("\n");    // preserve line breaks
            stripper.setWordSeparator(" ");
            String text = stripper.getText(document);
            log.debug("Extracted PDF text ({} chars)", text.length());
            return text;
        }
    }

    // ---- Main Parse Method ----
    public DocumentRecord parse(String raw, String fileName) {
        log.debug("Starting to parse text ({} chars) for file: {}", raw.length(), fileName);

        DocumentRecord doc = new DocumentRecord();
        doc.setFileName(fileName);
        doc.setRawText(raw);

        parseSeller(doc, raw);
        parseBuyer(doc, raw);
        parseDate(doc, raw);
        parseCreditNote(doc, raw);

        List<Item> items = parseItems(raw);
        doc.setItems(items);
        doc.setTotalAmount(items.stream().mapToDouble(Item::getAmount).sum());

        log.debug("Finished parsing {}. Total items: {}", fileName, items.size());
        return doc;
    }

    // ---- Seller Info ----
    private void parseSeller(DocumentRecord doc, String raw) {
        Matcher m = Pattern.compile("(SAMARTH SEEDS PVT LTD)", Pattern.CASE_INSENSITIVE).matcher(raw);
        if (m.find()) {
            doc.setSellerName(m.group(1).trim());
            log.debug("Seller Name: {}", doc.getSellerName());
        } else log.warn("Seller not found");
    }
    private void parseGstin(DocumentRecord doc, String raw) {
        Matcher m = Pattern.compile("\\b\\d{2}[A-Z]{5}\\d{4}[A-Z]{1}[A-Z0-9]{1}Z[A-Z0-9]{1}\\b")
                .matcher(raw);
        if (m.find()) {
            doc.setGstin(m.group());
            log.debug("Seller GSTIN: {}", doc.getGstin());
        } else {
            log.warn("GSTIN not found");
            doc.setGstin("");
        }
    }


    // ---- Buyer Info ----
    private void parseBuyer(DocumentRecord doc, String raw) {
        Matcher m = Pattern.compile("Buyer \\(Bill to\\)\\s*([\\s\\S]+?)State", Pattern.CASE_INSENSITIVE).matcher(raw);
        if (m.find()) {
            String[] lines = m.group(1).trim().split("\\r?\\n");
            String buyerName = lines.length > 0 ? lines[0].trim() : m.group(1).trim();
            doc.setBuyerName(buyerName);
            log.debug("Buyer Name: {}", doc.getBuyerName());
        } else log.warn("Buyer not found");
    }
    private void parseBuyerLic(DocumentRecord doc, String raw) {
        Matcher m = Pattern.compile("Lic(?:ence)?\\s*No\\.?\\s*:?\\s*([A-Z0-9/-]+)",
                Pattern.CASE_INSENSITIVE).matcher(raw);
        if (m.find()) {
            doc.setLicno(m.group(1).trim());
            log.debug("Buyer Licence No: {}", doc.getLicno());
        } else {
            log.warn("Licence number not found");
            doc.setLicno("");
        }
    }


    // ---- Credit Note ----
    private void parseCreditNote(DocumentRecord doc, String raw) {
        Matcher m = Pattern.compile("Credit Note No\\.?\\s*[:\\-]?\\s*(\\S+)").matcher(raw);
        if (m.find()) {
            doc.setCreditNoteNo(m.group(1));
            log.debug("Credit Note No: {}", doc.getCreditNoteNo());
        } else log.warn("Credit Note not found");
    }

    // ---- Date ----
    private void parseDate(DocumentRecord doc, String raw) {
        Matcher m = Pattern.compile("(\\d{1,2}-[A-Za-z]{3}-\\d{2,4})").matcher(raw);
        if (m.find()) {
            LocalDate date = parseDateString(m.group(1));
            doc.setDate(date);
            log.debug("Parsed Date: {}", doc.getDate());
        } else log.warn("Date not found");
    }

    private LocalDate parseDateString(String d) {
        for (DateTimeFormatter f : dateFormats) {
            try { return LocalDate.parse(d, f); }
            catch (Exception e) { log.trace("Date format {} did not match {}", f, d); }
        }
        log.warn("Could not parse date: {}", d);
        return null;
    }

    // ---- Items Parsing with multi-line support and detailed logging ----
    private List<Item> parseItems(String raw) {
        List<Item> items = new ArrayList<>();
        String[] lines = raw.split("\\r?\\n");

        Item currentItem = null;
        StringBuilder descriptionBuilder = new StringBuilder();
        StringBuilder amountLineBuilder = new StringBuilder();

        for (String line : lines) {
            String trimmed = line.trim();
            if (trimmed.isEmpty()) continue;
            if (isFooterLine(trimmed)) {
                log.debug("Skipping footer/meta line: {}", trimmed);
                continue;
            }

            // New item starts with a number
            if (trimmed.matches("^\\d+\\s+.*")) {
                if (currentItem != null) {
                    parseAmountAndHSN(currentItem, amountLineBuilder.toString());
                    items.add(currentItem);
                    log.debug("Saved Item: {}", currentItem);
                }
                currentItem = new Item();
//                descriptionBuilder.setLength(0);
//                amountLineBuilder.setLength(0);
//                descriptionBuilder.append(trimmed);
//                currentItem.setDescription(descriptionBuilder.toString().trim());
//                log.debug("New Item Description: {}", currentItem.getDescription());
                currentItem.setBatch("DEFAULT");
                currentItem.setQuantity(0);
                currentItem.setRate(0.0);
                currentItem.setAmount(0.0);
                currentItem.setUnit("");
                log.debug("New Item Description: {}", currentItem.getDescription());

            }
            // Batch line
            else if (trimmed.toLowerCase().startsWith("batch") && currentItem != null) {
                Matcher mBatch = Pattern.compile(
                        "Batch\\s*:?\\s*([A-Z0-9-]+)\\s+(\\d+)\\s+bag", Pattern.CASE_INSENSITIVE
                ).matcher(trimmed);
                if (mBatch.find()) {
                    currentItem.setBatch(mBatch.group(1));
                    currentItem.setQuantity(Integer.parseInt(mBatch.group(2)));
                    log.debug("Parsed Batch: {} | Quantity: {}", currentItem.getBatch(), currentItem.getQuantity());
                }
            }
            // Amount / Rate / HSN line (usually has numbers + bag)
            else if (trimmed.matches(".*\\d.*bag.*") && currentItem != null) {
                amountLineBuilder.append(trimmed).append(" ");
            }
            // Any other line is part of description
            else if (currentItem != null) {
                descriptionBuilder.append(" ").append(trimmed);
                currentItem.setDescription(descriptionBuilder.toString().trim());
            }
        }

        // Save last item
        if (currentItem != null && !isFooterLine(currentItem.getDescription())) {
            parseAmountAndHSN(currentItem, amountLineBuilder.toString());
            items.add(currentItem);
            log.debug("Saved Item: {}", currentItem);
        }

        log.debug("Total items parsed: {}", items.size());
        return items;
    }
    private boolean isFooterLine(String text) {
        if (text == null) return false;
        String lower = text.toLowerCase();
        return lower.contains("amount chargeable")
                || lower.contains("tax amount")
                || lower.contains("authorised signatory")
                || lower.contains("computer generated")
                || lower.contains("bank details")
                || lower.contains("jurisdiction")
                || lower.contains("pan")
                || lower.contains("hsn/sac")
                || lower.contains("total")
                || lower.startsWith("inr ");
    }



    // ---- Extract Amount, Rate, Quantity, HSN from combined line ----
    private void parseAmountAndHSN(Item item, String line) {
        if (line == null || line.isEmpty()) return;
        try {
            line = line.replaceAll(",", "");
            Matcher m = Pattern.compile("(\\d+(?:\\.\\d+)?)").matcher(line);
            List<Double> numbers = new ArrayList<>();
            while (m.find()) numbers.add(Double.parseDouble(m.group(1)));

            if (numbers.size() >= 3) {
                item.setAmount(numbers.get(0));
                item.setRate(numbers.get(1));
                if (item.getQuantity() == 0) item.setQuantity(numbers.get(2).intValue());
            } else if (numbers.size() == 2) {
                item.setAmount(numbers.get(0));
                item.setRate(numbers.get(1));
            } else if (numbers.size() == 1) {
                item.setAmount(numbers.get(0));
            }

            // Extract HSN (6+ digits)
            Matcher hsnMatcher = Pattern.compile("\\b(\\d{6,})\\b").matcher(line);
            if (hsnMatcher.find()) item.setHsnSac(hsnMatcher.group(1));

            log.debug("Parsed Amount/Rate/HSN for '{}': amount={}, rate={}, quantity={}, hsn={}",
                    item.getDescription(), item.getAmount(), item.getRate(), item.getQuantity(), item.getHsnSac());

        } catch (Exception e) {
            log.warn("Could not parse amount/rate/HSN for '{}': {}", item.getDescription(), line);
        }
    }
}

