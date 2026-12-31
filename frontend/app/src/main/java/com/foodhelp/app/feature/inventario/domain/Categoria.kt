package com.foodhelp.app.feature.inventario.domain

enum class Categoria {
    LACTEOS,
    CARNES,
    VEGETALES,
    FRUTAS,
    BEBIDAS,
    PANADERIA,
    DESPENSA,
    CONGELADOS,
    OTROS;

    companion object {
        fun desdeServidor(valor: String?): Categoria =
            entries.firstOrNull { it.name == valor } ?: OTROS
    }
}
