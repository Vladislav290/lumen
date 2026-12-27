package io.github.lumen

/**
 * The people behind Lumen, shown on the About screen.
 *
 * Add yourself here in your first pull request: one line, newest at the bottom.
 * `github` is your username without the @. Avatars are drawn from initials, so the app
 * never needs the internet permission.
 */
object Team {
    const val REPO = "https://github.com/your-github/lumen"
    const val LICENSE = "Apache-2.0"

    val members = listOf(
        Member(name = "Your Name", github = "your-github", role = "Founder · design & code"),
    )
}

data class Member(val name: String, val github: String, val role: String) {
    val url get() = "https://github.com/$github"
    val initials get() = name.split(' ').filter { it.isNotBlank() }.take(2).joinToString("") { it.first().uppercase() }
}
