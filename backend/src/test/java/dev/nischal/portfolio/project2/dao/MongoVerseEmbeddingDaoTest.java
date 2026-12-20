package dev.nischal.portfolio.project2.dao;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class MongoVerseEmbeddingDaoTest {

    @Test
    void vectorsSurviveStorageExactly() {
        float[] vector = {0.12345678f, -1f, 0f, Float.MIN_VALUE};
        byte[] stored = MongoVerseEmbeddingDao.pack(vector);
        assertThat(stored).hasSize(16);
        assertThat(MongoVerseEmbeddingDao.unpack(stored)).containsExactly(vector);
    }
}
