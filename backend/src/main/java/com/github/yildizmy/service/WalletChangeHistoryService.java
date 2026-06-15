package com.github.yildizmy.service;

import com.github.yildizmy.config.MessageSourceConfig;
import com.github.yildizmy.domain.entity.User;
import com.github.yildizmy.domain.entity.Wallet;
import com.github.yildizmy.domain.entity.WalletChangeHistory;
import com.github.yildizmy.dto.response.WalletChangeHistoryResponse;
import com.github.yildizmy.dto.response.WalletRollbackResponse;
import com.github.yildizmy.exception.ElementAlreadyExistsException;
import com.github.yildizmy.exception.NoSuchElementFoundException;
import com.github.yildizmy.repository.UserRepository;
import com.github.yildizmy.repository.WalletChangeHistoryRepository;
import com.github.yildizmy.repository.WalletRepository;
import com.github.yildizmy.util.HashUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static com.github.yildizmy.common.MessageKeys.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class WalletChangeHistoryService {

    private final MessageSourceConfig messageConfig;
    private final WalletChangeHistoryRepository historyRepository;
    private final WalletRepository walletRepository;
    private final UserRepository userRepository;

    @Transactional
    public void recordChange(Wallet wallet, String oldName, String newName,
                             String oldIban, String newIban,
                             Long operatedBy, String sourceIp) {
        if (oldName == null && oldIban == null) {
            return;
        }

        if (oldName != null && oldName.equals(newName) && oldIban != null && oldIban.equals(newIban)) {
            return;
        }

        Optional<String> latestHashOpt = historyRepository.findLatestHashByWalletId(wallet.getId());
        String previousHash = latestHashOpt.orElse(null);

        String hashValue = calculateRecordHash(
                wallet.getId().toString(),
                oldName, newName, oldIban, newIban,
                operatedBy.toString(), sourceIp,
                LocalDateTime.now().toString(),
                previousHash
        );

        WalletChangeHistory history = new WalletChangeHistory();
        history.setWallet(wallet);
        history.setOldName(oldName);
        history.setNewName(newName);
        history.setOldIban(oldIban);
        history.setNewIban(newIban);
        history.setOperatedBy(operatedBy);
        history.setSourceIp(sourceIp);
        history.setPreviousHash(previousHash);
        history.setHashValue(hashValue);

        historyRepository.save(history);
        log.info(messageConfig.getMessage(INFO_WALLET_CHANGE_RECORDED,
                wallet.getId(), oldName, newName, oldIban, newIban));
    }

    @Transactional(readOnly = true)
    public List<WalletChangeHistoryResponse> getHistoryByWalletId(Long walletId) {
        if (!walletRepository.existsById(walletId)) {
            throw new NoSuchElementFoundException(messageConfig.getMessage(ERROR_WALLET_NOT_FOUND));
        }

        List<WalletChangeHistory> historyList = historyRepository.findByWalletIdOrderByCreatedAtDesc(walletId);

        return historyList.stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public WalletChangeHistoryResponse getHistoryById(Long historyId) {
        WalletChangeHistory history = historyRepository.findById(historyId)
                .orElseThrow(() -> new NoSuchElementFoundException(messageConfig.getMessage(ERROR_WALLET_HISTORY_NOT_FOUND)));
        return toResponse(history);
    }

    @Transactional
    public WalletRollbackResponse rollbackToHistory(Long historyId, String sourceIp) {
        WalletChangeHistory targetHistory = historyRepository.findById(historyId)
                .orElseThrow(() -> new NoSuchElementFoundException(messageConfig.getMessage(ERROR_WALLET_HISTORY_NOT_FOUND)));

        boolean hashValid = verifyHash(targetHistory);
        if (!hashValid) {
            throw new IllegalStateException(messageConfig.getMessage(ERROR_WALLET_HISTORY_TAMPERED));
        }

        Wallet wallet = targetHistory.getWallet();
        String previousName = wallet.getName();
        String previousIban = wallet.getIban();

        String rollbackName = targetHistory.getOldName() != null ? targetHistory.getOldName() : wallet.getName();
        String rollbackIban = targetHistory.getOldIban() != null ? targetHistory.getOldIban() : wallet.getIban();

        if (!rollbackIban.equalsIgnoreCase(wallet.getIban()) &&
                walletRepository.existsByIbanIgnoreCase(rollbackIban)) {
            throw new ElementAlreadyExistsException(messageConfig.getMessage(ERROR_WALLET_IBAN_EXISTS));
        }

        if (!rollbackName.equalsIgnoreCase(wallet.getName()) &&
                walletRepository.existsByUserIdAndNameIgnoreCase(wallet.getUser().getId(), rollbackName)) {
            throw new ElementAlreadyExistsException(messageConfig.getMessage(ERROR_WALLET_NAME_EXISTS));
        }

        wallet.setName(rollbackName);
        wallet.setIban(rollbackIban);
        walletRepository.save(wallet);

        Long currentUserId = getCurrentUserId();

        recordChange(wallet, previousName, rollbackName, previousIban, rollbackIban, currentUserId, sourceIp);

        WalletChangeHistory newHistory = historyRepository.findTopByWalletIdOrderByCreatedAtDesc(wallet.getId())
                .orElseThrow(() -> new NoSuchElementFoundException(messageConfig.getMessage(ERROR_WALLET_HISTORY_NOT_FOUND)));

        log.info(messageConfig.getMessage(INFO_WALLET_ROLLBACK, wallet.getId(), historyId));

        return new WalletRollbackResponse(
                wallet.getId(),
                previousName,
                previousIban,
                rollbackName,
                rollbackIban,
                historyId,
                newHistory.getId()
        );
    }

    @Transactional(readOnly = true)
    public boolean verifyChainIntegrity(Long walletId) {
        List<WalletChangeHistory> historyList = historyRepository.findByWalletIdOrderByCreatedAtDesc(walletId);

        if (historyList.isEmpty()) {
            return true;
        }

        for (int i = 0; i < historyList.size(); i++) {
            WalletChangeHistory current = historyList.get(i);

            if (!verifyHash(current)) {
                return false;
            }

            if (current.getPreviousHash() != null) {
                boolean previousHashExists = historyList.stream()
                        .anyMatch(h -> h.getId() < current.getId() && current.getPreviousHash().equals(h.getHashValue()));
                if (!previousHashExists && !historyRepository.existsByHashValue(current.getPreviousHash())) {
                    return false;
                }
            }
        }

        return true;
    }

    private boolean verifyHash(WalletChangeHistory history) {
        String calculatedHash = calculateRecordHash(
                history.getWallet().getId().toString(),
                history.getOldName(),
                history.getNewName(),
                history.getOldIban(),
                history.getNewIban(),
                history.getOperatedBy().toString(),
                history.getSourceIp(),
                history.getCreatedAt().toString(),
                history.getPreviousHash()
        );
        return calculatedHash.equals(history.getHashValue());
    }

    private String calculateRecordHash(String walletId, String oldName, String newName,
                                       String oldIban, String newIban, String operatedBy,
                                       String sourceIp, String createdAt, String previousHash) {
        return HashUtil.calculateHash(
                walletId,
                oldName, newName, oldIban, newIban,
                operatedBy, sourceIp, createdAt,
                previousHash != null ? previousHash : ""
        );
    }

    private Long getCurrentUserId() {
        Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        if (principal instanceof com.github.yildizmy.security.UserDetailsImpl userDetails) {
            return userDetails.getId();
        }
        return null;
    }

    private WalletChangeHistoryResponse toResponse(WalletChangeHistory history) {
        String username = userRepository.findById(history.getOperatedBy())
                .map(User::getUsername)
                .orElse("unknown");

        return new WalletChangeHistoryResponse(
                history.getId(),
                history.getWallet().getId(),
                history.getOldName(),
                history.getNewName(),
                history.getOldIban(),
                history.getNewIban(),
                history.getOperatedBy(),
                username,
                history.getSourceIp(),
                history.getCreatedAt(),
                verifyHash(history)
        );
    }
}
