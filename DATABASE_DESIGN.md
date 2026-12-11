# DATABASE_DESIGN — DompetKu

DompetKu menggunakan **Room Database** (`dompetku.db`, versi 1) dengan seluruh nilai nominal uang bertipe `Long` (Rupiah, tanpa `Float`/`Double`).

## Daftar Entity

1. **`wallets` (`WalletEntity`)**: `id`, `name`, `initialBalance`, `createdAt`, `updatedAt`.
2. **`transactions` (`TransactionEntity`)**: `id`, `walletId`, `destinationWalletId` (nullable, khusus `TRANSFER`), `type` (`INCOME`/`EXPENSE`/`TRANSFER`), `categoryId`, `amount`, `description`, `transactionDate`, `createdAt`, `updatedAt`.
   - Index pada `walletId`, `destinationWalletId`, `categoryId`, `transactionDate`.
3. **`categories` (`CategoryEntity`)**: `id`, `name`, `type` (`INCOME`/`EXPENSE`), `icon`, `color`.
4. **`budgets` (`BudgetEntity`)**: `id`, `categoryId`, `amount`, `month`, `year`, `createdAt`.
   - Unique index pada `(categoryId, month, year)`.
5. **`savings_goals` (`SavingsGoalEntity`)**: `id`, `name`, `targetAmount`, `savedAmount`, `targetDate`, `createdAt`.
6. **`recurring_transactions` (`RecurringTransactionEntity`)**: `id`, `walletId`, `categoryId`, `type`, `amount`, `description`, `frequency` (`DAILY`/`WEEKLY`/`MONTHLY`/`YEARLY`), `nextExecutionDate`, `isActive`.
7. **`app_settings` (`AppSettingsEntity`)**: `id`, `key`, `value`.

## Aturan Perhitungan Saldo & Integritas

- **Rumus Saldo Dompet**:
  `initialBalance + SUM(INCOME) - SUM(EXPENSE) + SUM(TRANSFER masuk) - SUM(TRANSFER keluar)`
- **Transfer**: Disimpan sebagai **satu record** `TransactionEntity` dengan `type = TRANSFER`. Tidak dihitung sebagai pemasukan maupun pengeluaran.
- **Transaksi Atomik**: Seluruh operasi tulis (simpan transaksi, hapus dompet, kontribusi tabungan, pemrosesan transaksi rutin, restore backup) dijalankan di dalam `database.withTransaction { ... }`.
- **Migrasi Aman**: `MIGRATION_1_2` disiapkan sebagai template migrasi non-destruktif tanpa `fallbackToDestructiveMigration()`.
