package org.avventomedia.app.telefyna.listen.mail

import org.avventomedia.app.telefyna.modal.Config

/** Wording of alert emails: the station's name, and its own signature when the config sets one. */
object EmailText {
    private const val PRODUCT = "Telefyna"
    private const val DEFAULT_SIGNATURE = "TelefynaBot"

    fun station(config: Config?): String = config?.name?.takeIf { it.isNotBlank() } ?: PRODUCT

    fun signature(config: Config?): String =
        config?.emailSignature?.takeIf { it.isNotBlank() }?.trim()?.let(::toHtml) ?: DEFAULT_SIGNATURE

    /** [greeting] is who the mail addresses, e.g. "admin"; [message] is the event's text, sent as it is. */
    fun body(greeting: String, message: String, config: Config?): String =
        "Dear $greeting,<br><br> $message <br><br><br>This is a ${toHtml(station(config))} system notification, " +
            "please don't respond to it.<br><br>${signature(config)}"

    private fun toHtml(text: String): String =
        text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\r\n", "\n").replace("\n", "<br>")
}
