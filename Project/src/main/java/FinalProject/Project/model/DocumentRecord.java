package FinalProject.Project.model;


import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDate;
import java.util.List;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor

@Document("documents")
public class DocumentRecord {

    @Id
    private String id;

    private String fileName;
    private String creditNoteNo;
    private LocalDate date;
    private String buyerName;
    private String gstin;
    private String sellerName;
    private String licno;
    private List<Item> items;
    private double totalAmount;

    private String rawText;
}
