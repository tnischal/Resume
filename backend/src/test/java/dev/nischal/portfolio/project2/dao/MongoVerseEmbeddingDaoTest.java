package dev.nischal.portfolio.project2.dao;

import org.bson.BinaryVector;
import org.bson.BsonBinary;
import org.bson.types.Binary;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class MongoVerseEmbeddingDaoTest {

    private final float[] vector = {0.12345678f, -1f, 0f, Float.MIN_VALUE};

    @Test
    void readsTheFloat32VectorType() {
        assertThat(MongoVerseEmbeddingDao.toFloats(BinaryVector.floatVector(vector))).containsExactly(vector);
    }

    @Test
    void readsTheVectorWhenTheDriverHandsItOverAsPlainBinary() {
        byte[] bytes = new BsonBinary(BinaryVector.floatVector(vector)).getData();
        assertThat(MongoVerseEmbeddingDao.toFloats(new Binary((byte) 9, bytes))).containsExactly(vector);
    }
}
