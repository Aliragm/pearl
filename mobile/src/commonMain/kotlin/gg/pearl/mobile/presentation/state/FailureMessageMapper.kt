package gg.pearl.mobile.presentation.state

import gg.pearl.mobile.domain.failure.AppFailure

fun AppFailure.toUserMessage(): String = when (this) {
    AppFailure.NoConnection ->
        "Sem conexão com a internet. Verifique sua rede e tente novamente."
    is AppFailure.InvalidResponse ->
        "Não foi possível interpretar a resposta do servidor. Tente novamente em instantes."
    is AppFailure.NotFound ->
        "O conteúdo solicitado não foi encontrado."
    is AppFailure.Unexpected ->
        "Ocorreu um erro inesperado. Tente novamente."
}
