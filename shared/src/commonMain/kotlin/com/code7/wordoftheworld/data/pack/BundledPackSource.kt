package com.code7.wordoftheworld.data.pack

import com.code7.wordoftheworld.resources.Res

/** The pack that ships with the app (Compose Multiplatform resource `files/content/pack.json`). */
fun PackSource.Companion.bundled(): PackSource =
    PackSource {
        Res.readBytes("files/content/pack.json").decodeToString()
    }
