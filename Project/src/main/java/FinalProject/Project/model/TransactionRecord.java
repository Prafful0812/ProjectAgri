package FinalProject.Project.model;

import org.springframework.data.annotation.Id;

import java.time.LocalDate;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.mongodb.core.mapping.Document;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Document("transactions")
public class TransactionRecord {


    @Id
    private String id;
    private String buyer;
    private String seller;
    private LocalDate date;
    private List<Item> items;
    private double totalAmount;
}



