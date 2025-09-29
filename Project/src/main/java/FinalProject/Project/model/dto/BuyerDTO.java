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
public class BuyerDTO {

    private String name;
    private String licNo;
    private String date;
    private List<ParsedItem> parsedItems;
}