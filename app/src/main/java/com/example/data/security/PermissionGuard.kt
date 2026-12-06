package com.example.data.security

import com.example.data.model.UserEntity

object PermissionGuard {
    fun requireActiveUser(user: UserEntity?) {
        if (user == null || !user.isActive) {
            throw SecurityException("Active authenticated user required.")
        }
    }

    fun requireAdmin(user: UserEntity?) {
        requireActiveUser(user)
        if (user?.isAdmin != true) {
            throw SecurityException("Admin permission required. Normal staff cannot perform this action.")
        }
    }

    fun canEditProducts(user: UserEntity?): Boolean =
        user != null && user.isActive && (user.isAdmin || user.canEditProducts)

    fun canDeleteProducts(user: UserEntity?): Boolean =
        user != null && user.isActive && (user.isAdmin || user.canDeleteProducts)

    fun canAdjustPriceInPos(user: UserEntity?): Boolean =
        user != null && user.isActive && (user.isAdmin || user.canAdjustPriceInPos)

    fun canApplyDiscountInPos(user: UserEntity?): Boolean =
        user != null && user.isActive && (user.isAdmin || user.canApplyDiscountInPos)

    fun canViewProfitAndCost(user: UserEntity?): Boolean =
        user != null && user.isActive && (user.isAdmin || user.canViewPurchaseCostAndProfit)

    fun canManagePurchases(user: UserEntity?): Boolean =
        user != null && user.isActive && (user.isAdmin || user.canManagePurchases)

    fun canManageExpenses(user: UserEntity?): Boolean =
        user != null && user.isActive && (user.isAdmin || user.canManageExpenses)

    fun canViewReportsAndExport(user: UserEntity?): Boolean =
        user != null && user.isActive && (user.isAdmin || user.canViewReportsAndExport)

    fun canManageKhataPayments(user: UserEntity?): Boolean =
        user != null && user.isActive && (user.isAdmin || user.canManageKhataPayments)

    fun canManageSettings(user: UserEntity?): Boolean =
        user != null && user.isActive && (user.isAdmin || user.canManageSettings)
}
