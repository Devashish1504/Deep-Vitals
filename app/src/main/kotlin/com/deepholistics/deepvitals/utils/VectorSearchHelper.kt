package com.deepholistics.deepvitals.utils

import com.deepholistics.deepvitals.domain.model.ReportChunk
import kotlin.math.sqrt

object VectorSearchHelper {

    /**
     * Calculates the cosine similarity between two float arrays.
     */
    fun cosineSimilarity(v1: FloatArray, v2: FloatArray): Float {
        if (v1.size != v2.size) return 0f
        
        var dotProduct = 0f
        var normA = 0f
        var normB = 0f
        
        for (i in v1.indices) {
            dotProduct += v1[i] * v2[i]
            normA += v1[i] * v1[i]
            normB += v2[i] * v2[i]
        }
        
        if (normA == 0f || normB == 0f) return 0f
        
        return dotProduct / (sqrt(normA) * sqrt(normB))
    }

    /**
     * Retrieves the top K most similar chunks for a given query embedding.
     */
    fun search(queryEmbedding: FloatArray, chunks: List<ReportChunk>, topK: Int = 3): List<Pair<ReportChunk, Float>> {
        return chunks.map { chunk ->
            chunk to cosineSimilarity(queryEmbedding, chunk.embedding)
        }
        .sortedByDescending { it.second }
        .take(topK)
    }
}
