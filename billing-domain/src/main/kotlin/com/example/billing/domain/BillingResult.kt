package com.example.billing.domain

/**
 * Représentation standardisée d'un résultat métier.
 *
 * Utilise les `data object` introduits avec Kotlin 1.9 pour les cas sans charge utile.
 */
sealed interface BillingResult<out T> {
    data class Success<T>(val value: T) : BillingResult<T>
    data class Invalid(val reasons: List<String>) : BillingResult<Nothing>
    data object NotFound : BillingResult<Nothing>
    data object Deleted : BillingResult<Nothing>

    inline fun onSuccess(block: (T) -> Unit): BillingResult<T> = apply {
        if (this is Success) block(value)
    }

    inline fun onInvalid(block: (Invalid) -> Unit): BillingResult<T> = apply {
        if (this is Invalid) block(this)
    }

    inline fun onNotFound(block: () -> Unit): BillingResult<T> = apply {
        if (this === NotFound) block()
    }

    inline fun onDeleted(block: () -> Unit): BillingResult<T> = apply {
        if (this === Deleted) block()
    }
}

inline fun <T, R> BillingResult<T>.map(transform: (T) -> R): BillingResult<R> =
    when (this) {
        is BillingResult.Success -> BillingResult.Success(transform(value))
        is BillingResult.Invalid -> this
        BillingResult.NotFound -> BillingResult.NotFound
        BillingResult.Deleted -> BillingResult.Deleted
    }

fun <T> BillingResult<T>.getOrNull(): T? = (this as? BillingResult.Success)?.value

fun BillingResult.Invalid.throwIfInvalid(): Nothing = throw IllegalArgumentException(reasons.joinToString("; "))
