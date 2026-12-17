package com.company.docs.search.repository;

import com.company.docs.search.dto.SemanticSearchResultDto;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class VectorSearchRepository {

    private final JdbcTemplate jdbcTemplate;

    public VectorSearchRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<SemanticSearchResultDto> searchSimilar(float[] queryEmbedding, UUID spaceId, UUID categoryId, int topK) {
        String sql = """
                SELECT
                  id,
                  document_id,
                  space_id,
                  category_id,
                  chunk_index,
                  title,
                  content,
                  space_name,
                  category_name,
                  1 - (embedding <=> CAST(? AS vector)) AS similarity
                FROM document_chunks
                WHERE embedding IS NOT NULL
                  AND (CAST(? AS uuid) IS NULL OR space_id = ?)
                  AND (CAST(? AS uuid) IS NULL OR category_id = ?)
                ORDER BY embedding <=> CAST(? AS vector)
                LIMIT ?
                """;
        String vector = toPgVector(queryEmbedding);
        return jdbcTemplate.query(
                sql,
                this::mapResult,
                vector,
                spaceId,
                spaceId,
                categoryId,
                categoryId,
                vector,
                topK
        );
    }

    public void updateEmbedding(Long chunkId, float[] embedding) {
        jdbcTemplate.update(
                "UPDATE document_chunks SET embedding = CAST(? AS vector), updated_at = CURRENT_TIMESTAMP WHERE id = ?",
                toPgVector(embedding),
                chunkId
        );
    }

    public String toPgVector(float[] embedding) {
        StringBuilder builder = new StringBuilder("[");
        for (int i = 0; i < embedding.length; i++) {
            if (i > 0) {
                builder.append(',');
            }
            builder.append(embedding[i]);
        }
        return builder.append(']').toString();
    }

    private SemanticSearchResultDto mapResult(ResultSet rs, int rowNum) throws SQLException {
        return new SemanticSearchResultDto(
                UUID.fromString(rs.getString("document_id")),
                rs.getLong("id"),
                rs.getInt("chunk_index"),
                rs.getString("title"),
                rs.getString("content"),
                UUID.fromString(rs.getString("space_id")),
                rs.getString("space_name"),
                UUID.fromString(rs.getString("category_id")),
                rs.getString("category_name"),
                rs.getDouble("similarity"),
                0.0,
                rs.getDouble("similarity")
        );
    }
}
