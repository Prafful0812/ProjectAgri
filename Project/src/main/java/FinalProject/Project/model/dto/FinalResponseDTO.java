package FinalProject.Project.model.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_EMPTY)
@JsonPropertyOrder({"documentId", "fileName", "Seller", "Buyer", "Inventory"})
public class FinalResponseDTO {

    private String documentId;
    private String fileName;

    @JsonProperty("Seller")
    private SellerDTO seller;

    @JsonProperty("Buyer")
    private BuyerDTO buyer;

    @JsonProperty("Inventory")
    private InventoryDTO inventory;
}