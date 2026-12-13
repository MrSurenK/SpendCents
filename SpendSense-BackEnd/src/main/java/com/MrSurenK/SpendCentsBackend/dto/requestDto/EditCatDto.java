package com.MrSurenK.SpendCentsBackend.dto.requestDto;

import com.MrSurenK.SpendCentsBackend.model.TransactionType;
import jakarta.validation.constraints.Size;
import lombok.Data;

//Only allow user to change name and transactionType
@Data
public class EditCatDto {

    @Size(max = 255)
    private String name;

    private TransactionType transactionType;
}
