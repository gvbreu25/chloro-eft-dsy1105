package cl.duoc.mascotas.model

import cl.duoc.mascotas.data.Credentials

enum class Mode(val label: String) {
    LOGIN("Ingresar"),
    REGISTER("Crear cuenta"),
    RECOVER("Restablecer clave"),
}

object AccountRules {
    fun name(value: String) = value.trim().length in 2..60

    fun validate(mode: Mode, form: Credentials): String? =
        when {
            form.email.length > 120 || !Regex("""[^@\s]+@[^@\s]+\.[^@\s]+""").matches(form.email) ->
                "Escribe un correo válido."
            form.password.isBlank() || form.password.length !in 8..100 ->
                "Usa entre 8 y 100 caracteres para la clave."
            mode == Mode.REGISTER && !name(form.name) -> "Escribe un nombre de 2 a 60 caracteres."
            mode == Mode.RECOVER && form.code.length != 24 ->
                "Ingresa el código de 24 caracteres del registro."
            else -> null
        }
}
