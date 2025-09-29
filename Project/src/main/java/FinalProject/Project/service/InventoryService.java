package FinalProject.Project.service;

import FinalProject.Project.model.Item;
import FinalProject.Project.model.SellerInventory;
import FinalProject.Project.model.TransactionRecord;
import FinalProject.Project.repository.SellerInventoryRepository;
import FinalProject.Project.repository.TransactionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.*;

@Service
public class InventoryService {

    private static final Logger log = LoggerFactory.getLogger(InventoryService.class);

    @Autowired
    private SellerInventoryRepository inventoryRepository;

    @Autowired
    private TransactionRepository transactionRepository;

    public static final List<String> DUMMY_SELLERS = List.of("SAMARTH SEEDS PVT LTD");
    public static final List<String> DUMMY_BUYERS = List.of("BALAJI SEEDS COMPANY");

    public void ensureInventoryForSeller(String seller, List<Item> items) {
        log.debug("Ensuring inventory for seller: {} ({} items)", seller, items.size());
        for (Item item : items) {
            String batch = (item.getBatch() == null || item.getBatch().isBlank()) ? "DEFAULT" : item.getBatch();
            Optional<SellerInventory> opt =
                    inventoryRepository.findBySellerNameAndItemDescriptionAndBatch(seller, item.getDescription(), batch);

            if (opt.isEmpty()) {
                SellerInventory inv = new SellerInventory();
                inv.setSellerName(seller);
                inv.setItemDescription(item.getDescription());
                inv.setBatch(batch);
                inv.setQuantityAvailable(100); // default stock
                inv.setHsnSac(item.getHsnSac());
                inventoryRepository.save(inv);
                log.debug("Created new inventory record for [{} / {} / batch:{}] with default stock 100",
                        seller, item.getDescription(), batch);
            } else {
                log.trace("Inventory already exists for [{} / {} / batch:{}]",
                        seller, item.getDescription(), batch);
            }
        }
    }


    public Map<String, Object> applyTransaction(String seller, String buyer, List<Item> items, LocalDate date) {
        log.debug("Applying transaction for seller='{}', buyer='{}', items={}", seller, buyer, items.size());
        ensureInventoryForSeller(seller, items);

        List<Map<String, Object>> itemReports = new ArrayList<>();

        for (Item item : items) {
            String desc = item.getDescription() != null
                    ? item.getDescription().toLowerCase()
                    : "";

            boolean isFooter = (item.getQuantity() <= 0 && item.getAmount() == 0)
                    || desc.contains("hsn/sac")
                    || desc.contains("amount chargeable")
                    || desc.contains("tax amount")
                    || desc.contains("bank")
                    || desc.contains("pan")
                    || desc.contains("jurisdiction")
                    || desc.contains("computer generated")
                    || desc.contains("authorised signatory")
                    || desc.contains("total")
                    || desc.startsWith("inr ");

            if (isFooter) {
                log.warn("Skipping non-stock line in inventory: {}", item.getDescription());
                continue;
            }
            String batch = (item.getBatch() == null || item.getBatch().isBlank()) ? "DEFAULT" : item.getBatch();
            SellerInventory inv = inventoryRepository
                    .findBySellerNameAndItemDescriptionAndBatch(seller, item.getDescription(), batch)
                    .orElseThrow(() -> new RuntimeException("Inventory missing for " + item.getDescription()));

            int before = inv.getQuantityAvailable();
            int bought = item.getQuantity();
            log.debug("Processing item '{}' batch '{}' : beforeQty={}, boughtQty={}", item.getDescription(), batch, before, bought);

            if (bought > before) {
                log.error("Not enough stock for '{}'. Available: {}, requested: {}", item.getDescription(), before, bought);
                throw new RuntimeException("Not enough stock for " + item.getDescription());
            }

            int after = before - bought;
            inv.setQuantityAvailable(after);
            inventoryRepository.save(inv);
            log.trace("Stock updated for '{}' (batch:{}): {} -> {}", item.getDescription(), batch, before, after);

            Map<String, Object> line = new HashMap<>();
            line.put("description", item.getDescription());
            line.put("batch", batch);
            line.put("beforeQty", before);
            line.put("boughtQty", bought);
            line.put("remainingQty", after);
            line.put("rate", item.getRate());
            itemReports.add(line);
        }

        TransactionRecord tx = new TransactionRecord();
        tx.setBuyer(buyer);
        tx.setSeller(seller);
        tx.setDate(date == null ? LocalDate.now() : date);
        tx.setItems(items);
        tx.setTotalAmount(items.stream().mapToDouble(Item::getAmount).sum());
        transactionRepository.save(tx);
        log.debug("Transaction saved with id={} (total amount={})", tx.getId(), tx.getTotalAmount());

        Map<String, Object> resp = new HashMap<>();
        resp.put("seller", seller);
        resp.put("buyer", buyer);
        resp.put("transactionId", tx.getId());
        resp.put("items", itemReports);

        log.debug("Transaction applied successfully for seller='{}', buyer='{}'.", seller, buyer);
        return resp;
    }
}
