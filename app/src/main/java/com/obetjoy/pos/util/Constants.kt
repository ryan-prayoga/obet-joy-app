package com.obetjoy.pos.util

object Constants {
    const val INVOICE_PREFIX = "OJ"

    // stock_movements.type
    const val MOVEMENT_INITIAL = "INITIAL"
    const val MOVEMENT_STOCK_IN = "STOCK_IN"
    const val MOVEMENT_SALE_USED = "SALE_USED"
    const val MOVEMENT_SALE_REVERSAL = "SALE_REVERSAL"
    const val MOVEMENT_ADJUSTMENT = "ADJUSTMENT"

    // transactions.status
    const val STATUS_DRAFT = "DRAFT"
    const val STATUS_COMPLETED = "COMPLETED"
    const val STATUS_CANCELLED = "CANCELLED"
    const val STATUS_VOID = "VOID"

    // transaction_items.itemType
    const val ITEM_TYPE_PRODUCT = "PRODUCT"
    const val ITEM_TYPE_SERVICE = "SERVICE"

    // transactions.paymentMethod
    const val PAYMENT_CASH = "CASH"
    const val PAYMENT_TRANSFER = "TRANSFER"
    const val PAYMENT_QRIS = "QRIS"

    // settings.key (Section 44) — dipakai nota (Phase 7) & profil bengkel/printer (Phase 9)
    const val SETTING_SHOP_NAME = "shop_name"
    const val SETTING_SHOP_ADDRESS = "shop_address"
    const val SETTING_SHOP_PHONE = "shop_phone"
    const val SETTING_PRINTER_PAPER_WIDTH = "printer_paper_width" // "58" | "80" (mm)
    const val SETTING_AUTO_SHOW_RECEIPT = "auto_show_receipt" // "true" | "false"

    const val PAPER_WIDTH_58MM = "58"
    const val PAPER_WIDTH_80MM = "80"
}
