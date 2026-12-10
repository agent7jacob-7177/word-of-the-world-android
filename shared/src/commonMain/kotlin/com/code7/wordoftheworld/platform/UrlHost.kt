package com.code7.wordoftheworld.platform

private val authorityPattern = Regex("^[A-Za-z][A-Za-z0-9+.-]*://([^/?#]*)")

/**
 * Host of an absolute URL such as `https://en.wiktionary.org/wiki/x`, or null if it has none.
 * Matches `android.net.Uri.getHost()` for the URLs the packs contain (locked by `UrlHostParityTest`).
 */
fun urlHost(url: String): String? {
    val authority = authorityPattern.find(url)?.groupValues?.get(1) ?: return null
    val hostAndPort = authority.substringAfterLast('@')
    val host =
        if (hostAndPort.startsWith("[")) {
            hostAndPort.substringBefore(']') + "]"
        } else {
            hostAndPort.substringBefore(':')
        }
    return host
}
