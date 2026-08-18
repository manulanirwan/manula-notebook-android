package com.example.data.retrieval

import com.example.data.local.entity.SourceChunkEntity
import com.example.data.local.entity.SourceEntity
import com.example.data.model.Citation
import java.util.Locale
import java.util.regex.Pattern

data class RetrievedContextResult(
    val formattedContext: String,
    val topChunks: List<SourceChunkEntity>,
    val citationMap: Map<Int, Citation> // Maps [1], [2] to Citation
)

class SourceRetrievalEngine {

    fun chunkSourceText(sourceId: Long, notebookId: Long, fullText: String, chunkSize: Int = 600): List<SourceChunkEntity> {
        if (fullText.isBlank()) return emptyList()

        val chunks = mutableListOf<SourceChunkEntity>()
        val paragraphs = fullText.split(Regex("\\n{2,}"))
        var currentChunkText = StringBuilder()
        var chunkIndex = 0
        var currentOffset = 0

        for (para in paragraphs) {
            val trimmed = para.trim()
            if (trimmed.isEmpty()) continue

            if (currentChunkText.length + trimmed.length > chunkSize && currentChunkText.isNotEmpty()) {
                chunks.add(
                    SourceChunkEntity(
                        sourceId = sourceId,
                        notebookId = notebookId,
                        chunkIndex = chunkIndex++,
                        chunkContent = currentChunkText.toString().trim(),
                        pageOrSection = "Section $chunkIndex",
                        charOffset = currentOffset
                    )
                )
                currentOffset += currentChunkText.length
                currentChunkText = StringBuilder()
            }

            if (currentChunkText.isNotEmpty()) currentChunkText.append("\n\n")
            currentChunkText.append(trimmed)
        }

        if (currentChunkText.isNotEmpty()) {
            chunks.add(
                SourceChunkEntity(
                    sourceId = sourceId,
                    notebookId = notebookId,
                    chunkIndex = chunkIndex++,
                    chunkContent = currentChunkText.toString().trim(),
                    pageOrSection = "Section $chunkIndex",
                    charOffset = currentOffset
                )
            )
        }

        return chunks
    }

    fun retrieveRelevantContext(
        query: String,
        sources: List<SourceEntity>,
        allChunks: List<SourceChunkEntity>,
        maxChunks: Int = 6
    ): RetrievedContextResult {
        if (sources.isEmpty() || allChunks.isEmpty()) {
            return RetrievedContextResult(
                formattedContext = "No notebook sources available.",
                topChunks = emptyList(),
                citationMap = emptyMap()
            )
        }

        val sourceMap = sources.associateBy { it.id }
        val queryTokens = tokenize(query)

        // Score chunks based on token frequency and title match
        val scoredChunks = allChunks.map { chunk ->
            val source = sourceMap[chunk.sourceId]
            val chunkTokens = tokenize(chunk.chunkContent)
            val titleTokens = source?.let { tokenize(it.title) } ?: emptySet()

            var score = 0
            for (token in queryTokens) {
                if (token in chunkTokens) score += 3
                if (token in titleTokens) score += 5
                // partial match
                if (chunk.chunkContent.contains(token, ignoreCase = true)) score += 1
            }

            Pair(chunk, score)
        }

        // Sort descending by score; if no keywords match, take first chunks evenly from sources
        val sorted = scoredChunks.sortedByDescending { it.second }
        val selectedChunks = if (sorted.firstOrNull()?.second ?: 0 > 0) {
            sorted.take(maxChunks).map { it.first }
        } else {
            // Fallback: balanced representation from available sources
            allChunks.take(maxChunks)
        }

        val contextBuilder = StringBuilder()
        val citationMap = mutableMapOf<Int, Citation>()

        selectedChunks.forEachIndexed { index, chunk ->
            val citationNumber = index + 1
            val source = sourceMap[chunk.sourceId]
            val sourceTitle = source?.title ?: "Source #${chunk.sourceId}"
            val section = chunk.pageOrSection.ifEmpty { "Section ${chunk.chunkIndex + 1}" }

            val excerpt = if (chunk.chunkContent.length > 120) {
                chunk.chunkContent.take(120).trim() + "..."
            } else {
                chunk.chunkContent
            }

            citationMap[citationNumber] = Citation(
                index = citationNumber,
                sourceId = chunk.sourceId,
                sourceTitle = sourceTitle,
                pageOrSection = section,
                excerpt = excerpt
            )

            contextBuilder.append("[$citationNumber] Source: \"$sourceTitle\" ($section)\n")
            contextBuilder.append("${chunk.chunkContent}\n\n")
        }

        return RetrievedContextResult(
            formattedContext = contextBuilder.toString().trim(),
            topChunks = selectedChunks,
            citationMap = citationMap
        )
    }

    fun extractUsedCitations(responseText: String, citationMap: Map<Int, Citation>): List<Citation> {
        val pattern = Pattern.compile("\\[(\\d+)\\]")
        val matcher = pattern.matcher(responseText)
        val usedIndices = linkedSetOf<Int>()
        while (matcher.find()) {
            val num = matcher.group(1)?.toIntOrNull()
            if (num != null && citationMap.containsKey(num)) {
                usedIndices.add(num)
            }
        }

        return if (usedIndices.isNotEmpty()) {
            usedIndices.mapNotNull { citationMap[it] }
        } else {
            // If no explicit bracket citations found, return primary sources cited in retrieval
            citationMap.values.take(3)
        }
    }

    private fun tokenize(text: String): Set<String> {
        return text.lowercase(Locale.ROOT)
            .replace(Regex("[^a-z0-9\\s]"), " ")
            .split(Regex("\\s+"))
            .filter { it.length > 2 && it !in STOP_WORDS }
            .toSet()
    }

    companion object {
        private val STOP_WORDS = setOf(
            "the", "and", "is", "in", "it", "of", "to", "a", "that", "this",
            "for", "on", "with", "as", "at", "by", "from", "an", "be", "are",
            "was", "were", "what", "which", "who", "when", "where", "how", "why"
        )
    }
}
