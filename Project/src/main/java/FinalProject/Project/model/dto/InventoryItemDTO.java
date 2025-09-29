package FinalProject.Project.model.dto;



import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;


@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor

public class InventoryItemDTO {

    private String description;
    private String batch;
    private int beforeQty;
    private int boughtQty;
    private int remainingQty;
    private double rate;
}