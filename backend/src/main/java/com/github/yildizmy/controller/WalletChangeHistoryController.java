package com.github.yildizmy.controller;

import com.github.yildizmy.dto.response.WalletChangeHistoryResponse;
import com.github.yildizmy.dto.response.WalletRollbackResponse;
import com.github.yildizmy.service.WalletChangeHistoryService;
import com.github.yildizmy.util.IpUtil;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/wallets")
@RequiredArgsConstructor
public class WalletChangeHistoryController {

    private final WalletChangeHistoryService historyService;
    private final HttpServletRequest request;

    @PreAuthorize("hasRole(T(com.github.yildizmy.domain.enums.RoleType).ROLE_USER)")
    @GetMapping("/{walletId}/history")
    public ResponseEntity<List<WalletChangeHistoryResponse>> getWalletHistory(@PathVariable Long walletId) {
        final List<WalletChangeHistoryResponse> response = historyService.getHistoryByWalletId(walletId);
        return ResponseEntity.ok(response);
    }

    @PreAuthorize("hasRole(T(com.github.yildizmy.domain.enums.RoleType).ROLE_USER)")
    @GetMapping("/history/{historyId}")
    public ResponseEntity<WalletChangeHistoryResponse> getHistoryById(@PathVariable Long historyId) {
        final WalletChangeHistoryResponse response = historyService.getHistoryById(historyId);
        return ResponseEntity.ok(response);
    }

    @PreAuthorize("hasRole(T(com.github.yildizmy.domain.enums.RoleType).ROLE_USER)")
    @PostMapping("/history/{historyId}/rollback")
    public ResponseEntity<WalletRollbackResponse> rollbackToHistory(@PathVariable Long historyId) {
        String sourceIp = IpUtil.getClientIp(request);
        final WalletRollbackResponse response = historyService.rollbackToHistory(historyId, sourceIp);
        return ResponseEntity.ok(response);
    }

    @PreAuthorize("hasRole(T(com.github.yildizmy.domain.enums.RoleType).ROLE_USER)")
    @GetMapping("/{walletId}/history/integrity")
    public ResponseEntity<Map<String, Object>> verifyChainIntegrity(@PathVariable Long walletId) {
        boolean valid = historyService.verifyChainIntegrity(walletId);
        return ResponseEntity.ok(Map.of(
                "walletId", walletId,
                "integrityValid", valid
        ));
    }
}
