-- Storage metadata for evidence files, used for the S3 cost controls:
--   s3_key       object key in the bucket (NULL for links that are not stored in our bucket, e.g. seed data)
--   size_bytes   object size, summed to enforce the total storage quota
--   content_hash SHA-256 of the file, so an identical file is stored once and reused
ALTER TABLE evidences ADD COLUMN s3_key VARCHAR(255);
ALTER TABLE evidences ADD COLUMN size_bytes BIGINT NOT NULL DEFAULT 0;
ALTER TABLE evidences ADD COLUMN content_hash VARCHAR(64);

-- Files uploaded before this migration were saved as https://<bucket>.s3.amazonaws.com/<key>.
-- Their sizes are unknown (0), so they don't count towards the quota until re-measured.
UPDATE evidences
SET s3_key = substring(url from '^https://[^/]+\.s3\.amazonaws\.com/(.+)$')
WHERE url ~ '^https://[^/]+\.s3\.amazonaws\.com/.+';

CREATE INDEX idx_evidences_content_hash ON evidences (content_hash);
CREATE INDEX idx_evidences_s3_key ON evidences (s3_key);
