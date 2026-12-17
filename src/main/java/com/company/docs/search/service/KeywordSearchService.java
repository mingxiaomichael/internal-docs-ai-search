package com.company.docs.search.service;

import com.company.docs.search.dto.SemanticSearchResultDto;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class KeywordSearchService {

    private final JdbcTemplate jdbcTemplate;

    public KeywordSearchService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<SemanticSearchResultDto> search(String query, UUID spaceId, UUID categoryId, int topK) {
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
                  ts_rank_cd(
                    to_tsvector('english', coalesce(title, '') || ' ' || coalesce(content, '')),
                    plainto_tsquery('english', ?)
                  ) AS keyword_score
                FROM document_chunks
                WHERE to_tsvector('english', coalesce(title, '') || ' ' || coalesce(content, ''))
                      @@ plainto_tsquery('english', ?)
                  AND (CAST(? AS uuid) IS NULL OR space_id = ?)
                  AND (CAST(? AS uuid) IS NULL OR category_id = ?)
                ORDER BY keyword_score DESC
                LIMIT ?
                """;
        return jdbcTemplate.query(
                sql,
                (rs, rowNum) -> new SemanticSearchResultDto(
                        UUID.fromString(rs.getString("document_id")),
                        rs.getLong("id"),
                        rs.getInt("chunk_index"),
                        rs.getString("title"),
                        rs.getString("content"),
                        UUID.fromString(rs.getString("space_id")),
                        rs.getString("space_name"),
                        UUID.fromString(rs.getString("category_id")),
                        rs.getString("category_name"),
                        0.0,
                        rs.getDouble("keyword_score"),
                        rs.getDouble("keyword_score")
                ),
                query,
                query,
                spaceId,
                spaceId,
                categoryId,
                categoryId,
                topK
        );
    }
}
