package FinalProject.Project.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor

@Document("inventories")
public class SellerInventory {

    @Id
    private String id;

    private String sellerName;       // e.g., SAMARTH SEEDS PVT LTD
    private String itemDescription;  // e.g., SOYABEAN JS-335 (NARMADA) C/S 30 KG
    private String batch;            // e.g., OCT24-12-814-168
    private int quantityAvailable;   // Stock left after transactions
    private String hsnSac;
}
