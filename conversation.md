# 钱包 IBAN 变更历史追踪

> **Workspace:** /home/jiangyong/ws/bytedance/solo0601/JY-077/JY-077-25

---

**User**

为钱包名称与 IBAN 变更新增“历史版本追踪”，要求记录每次变更前后值、操作人、来源 IP 与时间戳，提供按钱包查询变更轨迹接口，并支持回滚到任意历史版本，并保证审计事件不可篡改。

**Assistant**

现在我开始实现功能。首先创建钱包变更历史记录实体和数据库迁移脚本。

现在创建 Repository、哈希工具类和响应 DTO：


现在创建响应 DTO 和服务类：



现在创建 WalletChangeHistoryService 服务类：



现在我需要检查 UserRepository 是否存在，并更新 WalletService 来记录变更历史：



现在更新 WalletService 来在变更时自动记录历史：





现在创建 Controller 接口并更新消息键：







现在更新消息键和配置：











现在验证代码编译：


















发现变量名冲突问题，需要修复：








编译成功！现在让我运行诊断检查：











钱包名称与 IBAN 变更的历史版本追踪功能已完成实现，所有代码编译通过且无诊断错误。

## 功能实现总结

### 核心设计思路

本次实现采用了**区块链式哈希链**的设计思想来保证审计事件的不可篡改性，每条变更记录通过 SHA-256 哈希计算包含前一条记录的哈希值，形成完整的历史记录

### 1. 新增文件

**实体与数据库层：
- [WalletChangeHistory.java](file:///home/jiangyong/ws/bytedance/solo0601/JY-077/JY-077-25/backend/src/main/java/com/github/yildizmy/domain/entity/WalletChangeHistory.java) - 历史记录实体，存储变更前后值、操作人、IP、时间戳及哈希值

- [V6__add_wallet_change_history.sql](file:///home/jiangyong/ws/bytedance/solo0601/JY-077/JY-077-25/backend/src/main/resources/db/migration/V6__add_wallet_change_history.sql) - 数据库迁移脚本

**数据访问层：
- [WalletChangeHistoryRepository.java](file:///home/jiangyong/ws/bytedance/solo0601/JY-077/JY-077-25/backend/src/main/java/com/github/yildizmy/repository/WalletChangeHistoryRepository.java) - 历史记录仓储接口

**工具类：
- [HashUtil.java](file:///home/jiangyong/ws/bytedance/solo0601/JY-077/JY-077-25/backend/src/main/java/com/github/yildizmy/util/HashUtil.java) - SHA-256 哈希计算工具

- [IpUtil.java](file:///home/jiangyong/ws/bytedance/solo0601/JY-077/JY-077-25/backend/src/main/java/com/github/yildizmy/util/IpUtil.java) - 客户端 IP 获取工具，支持多级代理

**DTO 响应类：
- [WalletChangeHistoryResponse.java](file:///home/jiangyong/ws/bytedance/solo0601/JY-077/JY-077-25/backend/src/main/java/com/github/yildizmy/dto/response/WalletChangeHistoryResponse.java)

- [WalletRollbackResponse.java](file:///home/jiangyong/ws/bytedance/solo0601/JY-077/JY-077-25/backend/src/main/java/com/github/yildizmy/dto/response/WalletRollbackResponse.java)

**服务层：
- [WalletChangeHistoryService.java](file:///home/jiangyong/ws/bytedance/solo0601/JY-077/JY-077-25/backend/src/main/java/com/github/yildizmy/service/WalletChangeHistoryService.java) - 核心业务逻辑，包含记录、查询、回滚、哈希校验

**控制层：
- [WalletChangeHistoryController.java](file:///home/jiangyong/ws/bytedance/solo0601/JY-077/JY-077-25/backend/src/main/java/com/github/yildizmy/controller/WalletChangeHistoryController.java) - REST API 接口

### 2. 修改的文件

- [WalletService.java](file:///home/jiangyong/ws/bytedance/solo0601/JY-077/JY-077-25/backend/src/main/java/com/github/yildizmy/service/WalletService.java#L217-L264) - 在 update 方法中自动检测名称/IBAN 变更并记录历史

- [MessageKeys.java](file:///home/jiangyong/ws/bytedance/solo0601/JY-077/JY-077-25/backend/src/main/java/com/github/yildizmy/common/MessageKeys.java) - 新增消息键

- [messages.properties](file:///home/jiangyong/ws/bytedance/solo0601/JY-077/JY-077-25/backend/src/main/resources/messages.properties) - 新增消息文本

### 3. API 接口

| 方法 | 路径 | 功能 |
|------|------|------|
| GET | `/api/v1/wallets/{walletId}/history | 按钱包查询变更轨迹 |
| GET | `/api/v1/wallets/history/{historyId} | 查询单条历史记录 |
| POST | `/api/v1/wallets/history/{historyId}/rollback | 回滚到指定历史版本 |
| GET | `/api/v1/wallets/{walletId}/history/integrity | 验证整条哈希链完整性 |

### 4. 防篡改机制

- 每条记录的 `hash_value` 由以下内容计算生成：
  `walletId + oldName + newName + oldIban + newIban + operatedBy + sourceIp + createdAt + previousHash

- `previous_hash` 指向上一条记录的哈希，形成链式结构

- 回滚前自动验证目标记录哈希；可主动校验整条链

- 每条记录返回时包含 `hashValid` 字段标识该条记录哈希是否有效

### 5. 记录的字段

- `old_name` / `new_name` - 变更前后钱包名称
- `old_iban` / `new_iban` - 变更前后 IBAN
- `operated_by` - 操作人用户 ID
- `source_ip` - 来源 IP 地址
- `created_at` - 操作时间戳
- `hash_value` - 本条记录哈希
- `previous_hash` - 前条记录哈希

---

