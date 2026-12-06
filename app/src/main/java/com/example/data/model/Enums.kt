package com.example.data.model

enum class UserRole {
    OWNER_ADMIN,
    STAFF
}

enum class AppLanguage(val code: String, val label: String) {
    BENGALI("bn", "বাংলা"),
    ENGLISH("en", "English")
}

enum class PaymentMethod(val bnLabel: String, val enLabel: String) {
    CASH("ক্যাশ", "Cash"),
    BKASH("বিকাশ", "bKash"),
    NAGAD("নগদ", "Nagad"),
    BANK("ব্যাংক", "Bank")
}

enum class CashTxType {
    SALE_INCOME,
    CUSTOMER_DUE_PAYMENT,
    PURCHASE_PAYMENT,
    SUPPLIER_DUE_PAYMENT,
    EXPENSE,
    MANUAL_CASH_IN,
    MANUAL_CASH_OUT
}

enum class LedgerEntryType {
    CREDIT_DEBIT,
    PAYMENT_SETTLEMENT,
    ADJUSTMENT
}

enum class ExpenseCategory(val bnLabel: String, val enLabel: String) {
    RENT("দোকান ভাড়া", "Shop Rent"),
    ELECTRICITY("বিদ্যুৎ বিল", "Electricity"),
    SALARY("কর্মচারী বেতন", "Staff Salary"),
    TRANSPORT("পরিবহন খরচ", "Transport"),
    PACKAGING("প্যাকেজিং ও ব্যাগ", "Packaging & Bags"),
    MAINTENANCE("মেরামত ও রক্ষণাবেক্ষণ", "Maintenance"),
    OTHER("অন্যান্য খরচ", "Other")
}

enum class ReportPeriod(val bnLabel: String, val enLabel: String) {
    TODAY("আজ", "Today"),
    WEEKLY("সাপ্তাহিক", "Weekly"),
    MONTHLY("মাসিক", "Monthly"),
    ALL("সকল", "All Time")
}

enum class ReportTab(val bnLabel: String, val enLabel: String) {
    PROFIT_LOSS("লাভ-ক্ষতি", "Profit & Loss"),
    SALES("বিক্রয়", "Sales"),
    PURCHASES("ক্রয়", "Purchases"),
    EXPENSES("খরচ", "Expenses"),
    CUSTOMER_DUE("গ্রাহক বাকি", "Customer Due"),
    SUPPLIER_DUE("সাপ্লায়ার বাকি", "Supplier Due"),
    STOCK("স্টক", "Stock")
}
