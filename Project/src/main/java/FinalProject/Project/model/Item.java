package FinalProject.Project.model;


import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.mongodb.core.mapping.Document;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor

@Document("items")
public class Item {

    private String description;       // eg. SOYABEAN JS-335 (NARMADA) C/S 30 KG
    private String batch;             // eg. OCT24-12-814-168
    private String hsnSac;            // eg. 12099990
    private String unit;              // eg.  bag / kg / etc.
    private int quantity;             // eg.  14
    private double rate;              // eg.  2050.0
    private double amount;            // eg.  28700.0

    private boolean verifiedByCompany;
}