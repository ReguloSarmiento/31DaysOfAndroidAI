package com.example.yaad.data.ai

import kotlin.math.sqrt

/** Computes the dot product of two float vectors. */
fun dot(a: FloatArray, b: FloatArray): Float {
    require(a.size == b.size) { "Vectors from different models: ${a.size} and ${b.size}" }
    var sum = 0f
    for (i in a.indices) sum += a[i] * b[i]
    return sum
}

/** Scales a vector to length 1 (L2 normalization). */
fun normalize(v: FloatArray): FloatArray {
    val length = sqrt(dot(v, v))
    return if (length == 0f) v else FloatArray(v.size) { v[it] / length }
}

/** Computes the cosine similarity between two vectors. */
fun cosine(a: FloatArray, b: FloatArray): Float =
    dot(normalize(a), normalize(b))
