package co.com.coexito.bupas.domain.common

import java.math.BigDecimal
import java.math.RoundingMode

private const val MONEY_SCALE = 2

/**
 * Aritmética monetaria de dominio basada en [BigDecimal] para evitar errores de
 * redondeo de punto flotante en los totales de compra BUPAS (HU-006).
 */
fun roundMoney(amount: Double): Double =
    BigDecimal.valueOf(amount)
        .setScale(MONEY_SCALE, RoundingMode.HALF_UP)
        .toDouble()

fun multiplyMoney(quantity: Int, unitPrice: Double): Double =
    BigDecimal.valueOf(unitPrice)
        .multiply(BigDecimal.valueOf(quantity.toLong()))
        .setScale(MONEY_SCALE, RoundingMode.HALF_UP)
        .toDouble()

fun sumMoney(values: Iterable<Double>): Double =
    values.fold(BigDecimal.ZERO) { accumulator, value ->
        accumulator + BigDecimal.valueOf(value)
    }.setScale(MONEY_SCALE, RoundingMode.HALF_UP).toDouble()
