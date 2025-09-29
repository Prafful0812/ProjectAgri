package FinalProject.Project.model.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor

public class SellerDTO {

    private String name;
    private String gstin;
    private String creditNoteNo;
    private String date;
}
