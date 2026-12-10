package com.melodix.app

import java.util.Locale

/** Locale-independent case normalization for search, mood matching and stable sorting. */
internal fun String.localeSafeLowercase(): String = lowercase(Locale.ROOT)
