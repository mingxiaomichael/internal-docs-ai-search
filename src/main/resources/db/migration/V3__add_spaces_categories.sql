CREATE TABLE spaces (
    id UUID PRIMARY KEY,
    name VARCHAR(255) NOT NULL UNIQUE,
    description TEXT,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL
);

CREATE TABLE categories (
    id UUID PRIMARY KEY,
    space_id UUID NOT NULL REFERENCES spaces(id) ON DELETE CASCADE,
    name VARCHAR(255) NOT NULL,
    description TEXT,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL,
    CONSTRAINT uk_categories_space_name UNIQUE (space_id, name)
);

CREATE INDEX idx_spaces_name ON spaces (name);
CREATE INDEX idx_categories_space_id ON categories (space_id);

INSERT INTO spaces (id, name, description, created_at, updated_at)
VALUES (
    '00000000-0000-0000-0000-000000000001',
    'Work',
    'Default space migrated from document types',
    CURRENT_TIMESTAMP,
    CURRENT_TIMESTAMP
);

INSERT INTO categories (id, space_id, name, description, created_at, updated_at)
SELECT
    gen_random_uuid(),
    '00000000-0000-0000-0000-000000000001',
    initcap(lower(replace(doc_type, '_', ' '))),
    'Migrated from document type ' || doc_type,
    CURRENT_TIMESTAMP,
    CURRENT_TIMESTAMP
FROM (
    SELECT DISTINCT doc_type
    FROM documents
    UNION
    SELECT DISTINCT doc_type
    FROM document_chunks
) migrated_types
WHERE doc_type IS NOT NULL;

ALTER TABLE documents ADD COLUMN category_id UUID;

UPDATE documents document
SET category_id = category.id
FROM categories category
WHERE category.space_id = '00000000-0000-0000-0000-000000000001'
  AND category.name = initcap(lower(replace(document.doc_type, '_', ' ')));

ALTER TABLE documents ALTER COLUMN category_id SET NOT NULL;
ALTER TABLE documents
    ADD CONSTRAINT fk_documents_category
    FOREIGN KEY (category_id) REFERENCES categories(id);

CREATE INDEX idx_documents_category_id ON documents (category_id);

ALTER TABLE document_chunks ADD COLUMN space_id UUID;
ALTER TABLE document_chunks ADD COLUMN category_id UUID;
ALTER TABLE document_chunks ADD COLUMN space_name VARCHAR(255);
ALTER TABLE document_chunks ADD COLUMN category_name VARCHAR(255);

UPDATE document_chunks chunk
SET
    space_id = space.id,
    category_id = category.id,
    space_name = space.name,
    category_name = category.name
FROM categories category
JOIN spaces space ON space.id = category.space_id
WHERE category.space_id = '00000000-0000-0000-0000-000000000001'
  AND category.name = initcap(lower(replace(chunk.doc_type, '_', ' ')));

ALTER TABLE document_chunks ALTER COLUMN space_id SET NOT NULL;
ALTER TABLE document_chunks ALTER COLUMN category_id SET NOT NULL;
ALTER TABLE document_chunks ALTER COLUMN space_name SET NOT NULL;
ALTER TABLE document_chunks ALTER COLUMN category_name SET NOT NULL;

ALTER TABLE document_chunks
    ADD CONSTRAINT fk_document_chunks_space
    FOREIGN KEY (space_id) REFERENCES spaces(id);
ALTER TABLE document_chunks
    ADD CONSTRAINT fk_document_chunks_category
    FOREIGN KEY (category_id) REFERENCES categories(id);

CREATE INDEX idx_document_chunks_space_id ON document_chunks (space_id);
CREATE INDEX idx_document_chunks_category_id ON document_chunks (category_id);

DROP INDEX IF EXISTS idx_documents_doc_type;
DROP INDEX IF EXISTS idx_document_chunks_doc_type;

ALTER TABLE document_chunks DROP COLUMN doc_type;
ALTER TABLE documents DROP COLUMN doc_type;
