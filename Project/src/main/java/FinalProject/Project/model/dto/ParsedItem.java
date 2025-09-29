package FinalProject.Project.model.dto;


import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;


@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor

public class ParsedItem {

    private String description;
    private String batch;
    private String hsnSac;
    private String unit;
    private int quantity;
    private double rate;
    private double amount;
}