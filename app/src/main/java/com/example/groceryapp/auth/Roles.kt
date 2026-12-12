package com.example.groceryapp.auth

/** Role names stored in users/{uid}/role, plus the intent-extra keys used to pass them between screens. */
object Roles {
    const val BUYER = "buyer"
    const val SELLER = "seller"
    const val EXTRA_ROLE = "extra_role"
    const val EXTRA_PRODUCT_ID = "extra_product_id"
    const val EXTRA_SHOP_ID = "extra_shop_id"
}