package com.dalmuina.fraseafrase.core.data.catalog

import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/** String names declared by each interface locale under a `res` directory. */
internal object PackTextResources {

    private const val DEFAULT_LOCALE = "default"

    private val locales = listOf(DEFAULT_LOCALE, "es", "pt", "fr", "de", "it", "ru")

    /** Every interface locale, with an empty set for those without a `strings.xml`. */
    fun read(resDir: File): Map<String, Set<String>> = locales.associateWith { locale ->
        val values = if (locale == DEFAULT_LOCALE) "values" else "values-$locale"
        stringNames(File(resDir, "$values/strings.xml"))
    }

    private fun stringNames(file: File): Set<String> {
        if (!file.exists()) return emptySet()
        val nodes = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file).getElementsByTagName("string")
        return (0 until nodes.length).map { (nodes.item(it) as Element).getAttribute("name") }.toSet()
    }
}
