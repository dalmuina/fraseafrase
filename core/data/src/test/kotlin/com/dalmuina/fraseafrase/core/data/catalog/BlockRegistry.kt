package com.dalmuina.fraseafrase.core.data.catalog

/**
 * Contents of `blocks.txt`, one block per line as `<block>` or `<block> debug`. [blocks] includes the debug ones, as
 * they are valid blocks for the id format.
 */
data class BlockRegistry(val blocks: Set<String>, val debugBlocks: Set<String>) {

    companion object {
        private const val DEBUG_SUFFIX = " debug"

        fun parse(lines: List<String>): BlockRegistry {
            val entries = lines.map(String::trim).filter(String::isNotEmpty)
            val debug = entries.filter { it.endsWith(DEBUG_SUFFIX) }.map { it.removeSuffix(DEBUG_SUFFIX) }
            return BlockRegistry(
                blocks = entries.map { it.removeSuffix(DEBUG_SUFFIX) }.toSet(),
                debugBlocks = debug.toSet(),
            )
        }
    }
}
