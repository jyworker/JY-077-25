package com.github.yildizmy.repository;

import com.github.yildizmy.domain.entity.WalletChangeHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface WalletChangeHistoryRepository extends JpaRepository<WalletChangeHistory, Long> {

    List<WalletChangeHistory> findByWalletIdOrderByCreatedAtDesc(Long walletId);

    Optional<WalletChangeHistory> findTopByWalletIdOrderByCreatedAtDesc(Long walletId);

    @Query("SELECT h.hashValue FROM WalletChangeHistory h WHERE h.wallet.id = :walletId ORDER BY h.createdAt DESC LIMIT 1")
    Optional<String> findLatestHashByWalletId(Long walletId);

    boolean existsByHashValue(String hashValue);
}
