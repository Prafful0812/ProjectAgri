package FinalProject.Project.controller;

import FinalProject.Project.model.DocumentRecord;
import FinalProject.Project.model.Item;
import FinalProject.Project.model.dto.*;
import FinalProject.Project.repository.DocumentRepository;
import FinalProject.Project.service.InventoryService;
import FinalProject.Project.service.OcrService;
import FinalProject.Project.service.ParserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.nio.file.Files;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api")
public class DocumentController {

    private static final Logger log = LoggerFactory.getLogger(DocumentController.class);

    @Autowired private OcrService ocrService;
    @Autowired private ParserService parserService;
    @Autowired private DocumentRepository docRepo;
    @Autowired private InventoryService inventoryService;

    @PostMapping("/uploadPdf")
    public ResponseEntity<?> uploadPdf(@RequestParam("file") MultipartFile file) {
        File tempFile = null;
        try {
            log.debug("Received upload request: file name = {}, size = {} bytes",
                    file.getOriginalFilename(), file.getSize());

            // Save uploaded file temporarily
            tempFile = Files.createTempFile("upload-", ".pdf").toFile();
            file.transferTo(tempFile);
            log.debug("File saved to temp location: {}", tempFile.getAbsolutePath());

            // ---- 1) Extract text
            String text;
            try {
                log.debug("Calling OCR service...");
                text = ocrService.extractTextFromPdf(tempFile);
                log.debug("Text extracted ({} chars)", text.length());
            } catch (Exception e) {
                log.error("Text extraction failed", e);
                return ResponseEntity.status(500).body("Failed to extract text.");
            }

            // ---- 2) Parse PDF
            DocumentRecord doc = parserService.parse(text, file.getOriginalFilename());
            log.debug("Parsed document: {} ({} items)", doc.getId(), doc.getItems().size());
            docRepo.save(doc);

            // ---- 3) Keep only valid items (skip footer/empty lines)
            List<Item> validItems = doc.getItems().stream()
                    .filter(i -> {
                        String d = i.getDescription() != null ? i.getDescription().toLowerCase() : "";
                        return (i.getQuantity() > 0 || i.getAmount() > 0)
                                && !d.contains("hsn/sac")
                                && !d.contains("total")
                                && !d.contains("bank")
                                && !d.contains("amount chargeable")
                                && !d.startsWith("inr ");
                    })
                    .collect(Collectors.toList());

            doc.setItems(validItems);

            // ---- 4) Build Buyer & Seller DTOs
            String buyerName = doc.getBuyerName() != null
                    ? doc.getBuyerName().replaceAll("\\r", "").trim()
                    : "";

            BuyerDTO buyerDTO = new BuyerDTO(
                    buyerName,
                    doc.getLicno() != null ? doc.getLicno() : "",
                    doc.getDate() != null ? doc.getDate().toString() : "",
                    validItems.stream()
                            .map(i -> new ParsedItem(
                                    i.getDescription(),
                                    i.getBatch(),
                                    i.getHsnSac(),
                                    i.getUnit(),
                                    i.getQuantity(),
                                    i.getRate(),
                                    i.getAmount()))
                            .collect(Collectors.toList())
            );

            String sellerName = (doc.getSellerName() != null && !doc.getSellerName().isBlank())
                    ? doc.getSellerName()
                    : "Unknown Seller";

            SellerDTO sellerDTO = new SellerDTO(
                    sellerName,
                    doc.getGstin() != null ? doc.getGstin() : "",
                    doc.getCreditNoteNo() != null ? doc.getCreditNoteNo() : "",
                    doc.getDate() != null ? doc.getDate().toString() : ""
            );

            // ---- 5) Apply inventory only for valid items
            Map<String, Object> invMap = inventoryService.applyTransaction(
                    sellerName,
                    buyerName,
                    validItems,
                    doc.getDate()
            );

            List<InventoryItemDTO> invItems = ((List<Map<String, Object>>) invMap.get("items"))
                    .stream()
                    .map(m -> new InventoryItemDTO(
                            (String) m.get("description"),
                            (String) m.get("batch"),
                            ((Number) m.get("beforeQty")).intValue(),
                            ((Number) m.get("boughtQty")).intValue(),
                            ((Number) m.get("remainingQty")).intValue(),
                            ((Number) m.get("rate")).doubleValue()
                    ))
                    .collect(Collectors.toList());

            InventoryDTO inventoryDTO = new InventoryDTO(
                    (String) invMap.get("seller"),
                    buyerName,
                    (String) invMap.get("transactionId"),
                    invItems
            );

            // ---- 6) Final Response (seller → buyer → inventory order)
            FinalResponseDTO response = new FinalResponseDTO(
                    doc.getId(),
                    doc.getFileName(),
                    sellerDTO,
                    buyerDTO,
                    inventoryDTO
            );

            log.debug("Request processed successfully.");
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("Unexpected error: {}", e.getMessage(), e);
            return ResponseEntity.status(500).body("Internal server error.");
        } finally {
            if (tempFile != null && tempFile.exists()) {
                if (tempFile.delete()) {
                    log.debug("Temp file deleted: {}", tempFile.getName());
                }
            }
        }
    }
}

