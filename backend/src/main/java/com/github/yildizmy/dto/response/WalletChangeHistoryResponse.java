package com.github.yildizmy.dto.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class WalletChangeHistoryResponse {

    private Long id;
    private Long walletId;
    private String oldName;
    private String newName;
    private String oldIban;
    private String newIban;
    private Long operatedBy;
    private String operatedByUsername;
    private String sourceIp;
    private LocalDateTime createdAt;
    private boolean hashValid;
}
