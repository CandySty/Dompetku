package com.dompetku.data.database

import com.dompetku.data.entity.CategoryEntity
import com.dompetku.data.entity.CategoryType

object DefaultCategories {
    val list: List<CategoryEntity> = listOf(
        // Income categories
        CategoryEntity("cat_inc_salary", "Gaji", CategoryType.INCOME, "payments", 0xFF10B981),
        CategoryEntity("cat_inc_bonus", "Bonus", CategoryType.INCOME, "card_giftcard", 0xFF34D399),
        CategoryEntity("cat_inc_business", "Bisnis", CategoryType.INCOME, "storefront", 0xFF06B6D4),
        CategoryEntity("cat_inc_gift", "Hadiah", CategoryType.INCOME, "redeem", 0xFF8B5CF6),
        CategoryEntity("cat_inc_other", "Lainnya", CategoryType.INCOME, "more_horiz", 0xFF64748B),

        // Expense categories
        CategoryEntity("cat_exp_food", "Makanan", CategoryType.EXPENSE, "restaurant", 0xFFF59E0B),
        CategoryEntity("cat_exp_transport", "Transportasi", CategoryType.EXPENSE, "directions_car", 0xFF3B82F6),
        CategoryEntity("cat_exp_shopping", "Belanja", CategoryType.EXPENSE, "shopping_bag", 0xFFEC4899),
        CategoryEntity("cat_exp_bills", "Tagihan", CategoryType.EXPENSE, "receipt_long", 0xFFEF4444),
        CategoryEntity("cat_exp_entertainment", "Hiburan", CategoryType.EXPENSE, "movie", 0xFFA855F7),
        CategoryEntity("cat_exp_health", "Kesehatan", CategoryType.EXPENSE, "medical_services", 0xFF14B8A6),
        CategoryEntity("cat_exp_education", "Pendidikan", CategoryType.EXPENSE, "school", 0xFF6366F1),
        CategoryEntity("cat_exp_other", "Lainnya", CategoryType.EXPENSE, "more_horiz", 0xFF64748B)
    )
}
