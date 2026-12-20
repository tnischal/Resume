package dev.nischal.portfolio.project2.dao;

/**
 * Scalar quantization of embeddings to signed bytes, a quarter of the size of 32-bit floats. Each vector is scaled so
 * its largest component becomes ±127. Cosine similarity ignores the length of a vector, so the scale need not be kept,
 * and the ranking stays almost exactly the same.
 */
final class Int8Vectors {

    private Int8Vectors() {
    }

    static byte[] quantize(float[] vector) {
        float max = 0;
        for (float x : vector) max = Math.max(max, Math.abs(x));
        byte[] out = new byte[vector.length];
        if (max == 0) return out;
        float scale = 127f / max;
        for (int i = 0; i < vector.length; i++) out[i] = (byte) Math.round(vector[i] * scale);
        return out;
    }

    /** Back to a unit-length float vector, for the in-memory search. */
    static float[] toUnitFloats(byte[] quantized) {
        float[] out = new float[quantized.length];
        double sum = 0;
        for (int i = 0; i < quantized.length; i++) {
            out[i] = quantized[i];
            sum += out[i] * out[i];
        }
        float norm = (float) Math.sqrt(sum);
        if (norm > 0) for (int i = 0; i < out.length; i++) out[i] /= norm;
        return out;
    }
}
