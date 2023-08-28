package com.example.billing.domain

@DslMarker
annotation class ValidationDsl

@ValidationDsl
class ValidationScope internal constructor() {
    private val _errors = mutableListOf<String>()
    val errors: List<String> get() = _errors

    fun check(condition: Boolean, lazyMessage: () -> String) {
        if (!condition) {
            _errors += lazyMessage()
        }
    }
}

sealed interface ValidationResult {
    data object Valid : ValidationResult
    data class Invalid(val reasons: List<String>) : ValidationResult
}

fun validate(block: context(ValidationScope) () -> Unit): ValidationResult {
    val scope = ValidationScope()
    with(scope) {
        block()
    }
    return if (scope.errors.isEmpty()) {
        ValidationResult.Valid
    } else {
        ValidationResult.Invalid(scope.errors)
    }
}

context(ValidationScope)
fun CharSequence.mustNotBlank(fieldName: String) {
    check(isNotBlank()) { "$fieldName ne peut pas être vide." }
}

context(ValidationScope)
fun CharSequence.mustMatch(regex: Regex, fieldName: String, message: String) {
    check(regex.matches(this)) { message.ifBlank { "$fieldName n'a pas un format valide." } }
}

context(ValidationScope)
fun Int.mustBePositive(fieldName: String) {
    check(this > 0) { "$fieldName doit être strictement positif." }
}

context(ValidationScope)
fun Double.mustBePositive(fieldName: String) {
    check(this > 0.0) { "$fieldName doit être strictement positif." }
}

inline fun <T> ValidationResult.ifValid(block: () -> BillingResult<T>): BillingResult<T> =
    when (this) {
        ValidationResult.Valid -> block()
        is ValidationResult.Invalid -> BillingResult.Invalid(reasons)
    }

suspend inline fun <T> ValidationResult.ifValidSuspend(crossinline block: suspend () -> BillingResult<T>): BillingResult<T> =
    when (this) {
        ValidationResult.Valid -> block()
        is ValidationResult.Invalid -> BillingResult.Invalid(reasons)
    }
