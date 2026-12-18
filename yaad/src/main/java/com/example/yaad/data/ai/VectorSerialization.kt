package com.example.yaad.data.ai

import java.nio.ByteBuffer
import java.nio.ByteOrder

/** Serializes a float embedding vector into a little-endian byte array for Room storage. */
fun FloatArray.toBytes(): ByteArray =
    ByteBuffer.allocate(size * 4)
        .order(ByteOrder.LITTLE_ENDIAN)
        .also { it.asFloatBuffer().put(this) }
        .array()

/** Deserializes a byte array back into a FloatArray. */
fun ByteArray.toFloats(): FloatArray =
    FloatArray(size / 4).also {
        ByteBuffer.wrap(this)
            .order(ByteOrder.LITTLE_ENDIAN)
            .asFloatBuffer()
            .get(it)
    }
