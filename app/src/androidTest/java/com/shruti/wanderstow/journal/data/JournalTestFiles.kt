package com.shruti.wanderstow.journal.data

import android.content.Context
import android.content.ContextWrapper
import java.io.Closeable
import java.io.File

internal class JournalTestFiles(context: Context) : Closeable {
    private val root = File.createTempFile("journal-test-", null, context.cacheDir).apply {
        check(delete() && mkdir())
    }

    val context: Context = object : ContextWrapper(context) {
        override fun getCacheDir(): File = File(root, "cache").apply { mkdirs() }
        override fun getFilesDir(): File = File(root, "files").apply { mkdirs() }
    }

    override fun close() {
        root.deleteRecursively()
    }
}
