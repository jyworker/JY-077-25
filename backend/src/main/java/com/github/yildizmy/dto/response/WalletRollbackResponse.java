package com.github.yildizmy.dto.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class WalletRollbackResponse {

    private Long walletId;
    private String previousName;
    private String previousIban;
    private String currentName;
    private String currentIban;
    private Long rollbackFromHistoryId;
    private Long newHistoryId;
}
