package com.github.yildizmy.domain.entity;

import jakarta.persistence.*;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@EqualsAndHashCode(of = {"id"})
@Table(name = "wallet_change_history", indexes = {
        @Index(name = "wallet_change_history_wallet_id_idx", columnList = "wallet_id"),
        @Index(name = "wallet_change_history_created_at_idx", columnList = "created_at")
})
public class WalletChangeHistory {

    @Id
    @GeneratedValue(
            strategy = GenerationType.SEQUENCE,
            generator = "wallet_change_history_seq_gen"
    )
    @SequenceGenerator(
            name = "wallet_change_history_seq_gen",
            sequenceName = "wallet_change_history_seq",
            allocationSize = 1
    )
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "wallet_id", referencedColumnName = "id", nullable = false)
    private Wallet wallet;

    @Column(name = "old_name", length = 50)
    private String oldName;

    @Column(name = "new_name", length = 50)
    private String newName;

    @Column(name = "old_iban", length = 34)
    private String oldIban;

    @Column(name = "new_iban", length = 34)
    private String newIban;

    @Column(name = "operated_by", nullable = false)
    private Long operatedBy;

    @Column(name = "source_ip", length = 45, nullable = false)
    private String sourceIp;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "hash_value", length = 64, nullable = false)
    private String hashValue;

    @Column(name = "previous_hash", length = 64)
    private String previousHash;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
