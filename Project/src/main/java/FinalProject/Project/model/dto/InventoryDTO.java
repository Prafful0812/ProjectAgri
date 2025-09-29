package FinalProject.Project.model.dto;


import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;


@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class InventoryDTO {

    private String seller;
    private String buyer;
    private String transactionId;
    private List<InventoryItemDTO> items;
}