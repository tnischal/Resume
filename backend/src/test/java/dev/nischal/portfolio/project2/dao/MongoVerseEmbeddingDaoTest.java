package dev.nischal.portfolio.project2.dao;

import org.bson.BinaryVector;
import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class MongoVerseEmbeddingDaoTest {

    @Test
    void readsInt8VectorsBackAsUnitVectors() {
        float[] stored = MongoVerseEmbeddingDao.toFloats(BinaryVector.int8Vector(new byte[]{127, 0, -127, 0}));
        assertThat(stored[0]).isCloseTo((float) Math.sqrt(0.5), within(1e-6f));
        assertThat(stored[2]).isCloseTo((float) -Math.sqrt(0.5), within(1e-6f));
    }

    @Test
    void stillReadsFloat32Vectors() {
        float[] vector = {0.6f, 0.8f};
        assertThat(MongoVerseEmbeddingDao.toFloats(BinaryVector.floatVector(vector))).containsExactly(vector);
    }

    @Test
    void int8KeepsCosineSimilarityAlmostExact() {
        Random random = new Random(7);
        for (int trial = 0; trial < 50; trial++) {
            float[] a = unit(random, 512);
            float[] b = unit(random, 512);
            for (int i = 0; i < 512; i++) b[i] = 0.7f * a[i] + 0.3f * b[i];   // a related pair
            double exact = cosine(a, b);
            double quantized = cosine(Int8Vectors.toUnitFloats(Int8Vectors.quantize(a)), Int8Vectors.toUnitFloats(Int8Vectors.quantize(b)));
            assertThat(quantized).isCloseTo(exact, within(0.005));
        }
    }

    private static float[] unit(Random random, int n) {
        float[] v = new float[n];
        for (int i = 0; i < n; i++) v[i] = (float) random.nextGaussian();
        return normalize(v);
    }

    private static float[] normalize(float[] v) {
        double s = 0;
        for (float x : v) s += x * x;
        for (int i = 0; i < v.length; i++) v[i] /= (float) Math.sqrt(s);
        return v;
    }

    private static double cosine(float[] a, float[] b) {
        double dot = 0, na = 0, nb = 0;
        for (int i = 0; i < a.length; i++) {
            dot += a[i] * b[i];
            na += a[i] * a[i];
            nb += b[i] * b[i];
        }
        return dot / Math.sqrt(na * nb);
    }
}
