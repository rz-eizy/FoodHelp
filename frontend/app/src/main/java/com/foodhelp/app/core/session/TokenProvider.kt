package com.foodhelp.app.core.session

fun interface TokenProvider {
    fun getToken(): String?
}
