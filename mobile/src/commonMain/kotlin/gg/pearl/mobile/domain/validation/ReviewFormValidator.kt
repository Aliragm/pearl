package gg.pearl.mobile.domain.validation

data class ReviewFormValidation(
    val userNameError: String?,
    val emailError: String?,
    val titleError: String?,
    val contentError: String?,
    val starsError: String?,
) {
    val isValid: Boolean
        get() = userNameError == null &&
            emailError == null &&
            titleError == null &&
            contentError == null &&
            starsError == null
}

/**
 * Função pura de validação do formulário de avaliação.
 */
fun validateReviewForm(
    userName: String,
    email: String,
    title: String,
    content: String,
    stars: Int,
): ReviewFormValidation {
    val trimmedName = userName.trim()
    val trimmedEmail = email.trim()
    val trimmedTitle = title.trim()
    val trimmedContent = content.trim()

    val userNameError = when {
        trimmedName.isEmpty() -> "Informe seu nome de usuário."
        trimmedName.length < 3 -> "O nome deve ter pelo menos 3 caracteres."
        else -> null
    }

    val emailRegex = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    val emailError = when {
        trimmedEmail.isEmpty() -> "Informe seu e-mail."
        !emailRegex.matches(trimmedEmail) -> "Digite um endereço de e-mail válido (ex.: voce@dominio.com)."
        else -> null
    }

    val titleError = when {
        trimmedTitle.isEmpty() -> "Informe um título resumindo sua avaliação."
        trimmedTitle.length < 4 -> "O título deve ter pelo menos 4 caracteres."
        else -> null
    }

    val contentError = when {
        trimmedContent.isEmpty() -> "Escreva sua análise sobre o jogo."
        trimmedContent.length < 15 -> "A análise deve ter pelo menos 15 caracteres (atual: ${trimmedContent.length})."
        else -> null
    }

    val starsError = if (stars !in 1..5) {
        "Selecione uma nota entre 1 e 5 estrelas."
    } else {
        null
    }

    return ReviewFormValidation(
        userNameError = userNameError,
        emailError = emailError,
        titleError = titleError,
        contentError = contentError,
        starsError = starsError,
    )
}
