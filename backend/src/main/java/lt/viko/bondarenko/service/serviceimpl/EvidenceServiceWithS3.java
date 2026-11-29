package lt.viko.bondarenko.service.serviceimpl;

import com.amazonaws.HttpMethod;
import com.amazonaws.SdkClientException;
import com.amazonaws.services.s3.AmazonS3;
import com.amazonaws.services.s3.model.ObjectMetadata;
import com.amazonaws.services.s3.model.PutObjectRequest;
import com.amazonaws.services.s3.model.StorageClass;
import lombok.extern.slf4j.Slf4j;
import lt.viko.bondarenko.entity.Evidence;
import lt.viko.bondarenko.exception.EvidenceRejectedException;
import lt.viko.bondarenko.exception.FileUploadException;
import lt.viko.bondarenko.exception.IllegalFileNameException;
import lt.viko.bondarenko.exception.IllegalFileTypeException;
import lt.viko.bondarenko.repository.EvidenceRepository;
import lt.viko.bondarenko.service.EvidenceService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.unit.DataSize;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Date;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Uploads are {@code synchronized} so parallel requests can't both pass the quota check. Not {@code @Transactional}
 * on purpose: each repository call commits on its own, so the next caller sees the updated quota.
 */
@Slf4j
@Service
public class EvidenceServiceWithS3 implements EvidenceService {

    private static final byte[] PNG_SIGNATURE = { (byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n' };
    private static final byte[] JPEG_SIGNATURE = { (byte) 0xFF, (byte) 0xD8, (byte) 0xFF };
    private static final byte[] PDF_SIGNATURE = { '%', 'P', 'D', 'F', '-' };

    private final EvidenceRepository evidenceRepository;
    private final AmazonS3 amazonS3;
    private final String bucketName;
    private final long maxFileBytes;
    private final long maxTotalBytes;
    private final long maxObjects;
    private final boolean uploadsEnabled;
    private final Duration linkLifetime;

    public EvidenceServiceWithS3(EvidenceRepository evidenceRepository,
                                 AmazonS3 amazonS3,
                                 @Value("${cloud.aws.bucket}") String bucketName,
                                 @Value("${app.evidence.max-file-size:2MB}") DataSize maxFileSize,
                                 @Value("${app.evidence.max-total-size:100MB}") DataSize maxTotalSize,
                                 @Value("${app.evidence.max-objects:1000}") long maxObjects,
                                 @Value("${app.evidence.uploads-enabled:true}") boolean uploadsEnabled,
                                 @Value("${app.evidence.link-lifetime:15m}") Duration linkLifetime) {
        this.evidenceRepository = evidenceRepository;
        this.amazonS3 = amazonS3;
        this.bucketName = bucketName;
        this.maxFileBytes = maxFileSize.toBytes();
        this.maxTotalBytes = maxTotalSize.toBytes();
        this.maxObjects = maxObjects;
        this.uploadsEnabled = uploadsEnabled;
        this.linkLifetime = linkLifetime;
    }

    @Override
    public synchronized List<Evidence> saveEvidences(List<MultipartFile> files) {
        if (files == null || files.isEmpty()) {
            return List.of();
        }
        if (!uploadsEnabled) {
            throw new EvidenceRejectedException("File uploads are currently disabled. Submit the report without attachments.");
        }

        List<ValidFile> validFiles = files.stream().map(this::validate).toList();

        Map<String, ValidFile> newContents = new LinkedHashMap<>();
        Map<String, Evidence> storedContents = new LinkedHashMap<>();
        for (ValidFile file : validFiles) {
            if (newContents.containsKey(file.hash()) || storedContents.containsKey(file.hash())) {
                continue;
            }
            evidenceRepository.findFirstByContentHashAndS3KeyIsNotNull(file.hash()).ifPresentOrElse(
                    stored -> storedContents.put(file.hash(), stored),
                    () -> newContents.put(file.hash(), file));
        }

        if (!newContents.isEmpty()) {
            long newBytes = newContents.values().stream().mapToLong(f -> f.content().length).sum();
            long usedBytes = evidenceRepository.sumStoredBytes();
            long usedObjects = evidenceRepository.countStoredObjects();
            if (usedBytes + newBytes > maxTotalBytes || usedObjects + newContents.size() > maxObjects) {
                log.warn("Evidence storage quota reached: {} + {} bytes (max {}), {} + {} objects (max {})",
                        usedBytes, newBytes, maxTotalBytes, usedObjects, newContents.size(), maxObjects);
                throw new EvidenceRejectedException(
                        "Evidence storage is full. Submit the report without attachments or try again later.");
            }
        }

        Map<String, String> uploadedKeys = new LinkedHashMap<>();
        try {
            for (ValidFile file : newContents.values()) {
                String key = UUID.randomUUID() + "." + file.type().extension();
                upload(key, file);
                uploadedKeys.put(file.hash(), key);
            }
            List<Evidence> evidences = new ArrayList<>();
            for (ValidFile file : validFiles) {
                Evidence stored = storedContents.get(file.hash());
                String key = stored != null ? stored.getS3Key() : uploadedKeys.get(file.hash());
                evidences.add(newEvidence(key, file));
            }
            List<Evidence> saved = new ArrayList<>();
            evidenceRepository.saveAll(evidences).forEach(saved::add);
            log.info("Saved {} evidence file(s), {} uploaded, {} reused", saved.size(), uploadedKeys.size(),
                    validFiles.size() - uploadedKeys.size());
            return saved;
        } catch (RuntimeException e) {
            uploadedKeys.values().forEach(this::deleteObjectQuietly);
            throw e;
        }
    }

    @Override
    public synchronized void deleteEvidences(List<Evidence> evidences) {
        if (evidences == null || evidences.isEmpty()) {
            return;
        }
        Set<String> keys = new LinkedHashSet<>();
        evidences.forEach(evidence -> {
            if (evidence.getS3Key() != null) {
                keys.add(evidence.getS3Key());
            }
        });
        evidenceRepository.deleteAll(evidences);
        keys.stream()
                .filter(key -> !evidenceRepository.existsByS3Key(key))
                .forEach(this::deleteObjectQuietly);
    }

    @Override
    public String accessUrl(Evidence evidence) {
        if (evidence.getS3Key() == null) {
            return evidence.getUrl();
        }
        Date expiresAt = new Date(System.currentTimeMillis() + linkLifetime.toMillis());
        return amazonS3.generatePresignedUrl(bucketName, evidence.getS3Key(), expiresAt, HttpMethod.GET).toString();
    }

    private ValidFile validate(MultipartFile file) {
        String originalFilename = file.getOriginalFilename();
        if (originalFilename == null || !originalFilename.contains(".")) {
            throw new IllegalFileNameException("Invalid file name or missing extension");
        }
        FileType type = FileType.fromExtension(
                originalFilename.substring(originalFilename.lastIndexOf('.') + 1).toLowerCase());

        if (file.getSize() > maxFileBytes) {
            throw tooLarge(originalFilename);
        }
        byte[] content;
        try {
            content = file.getBytes();
        } catch (IOException e) {
            throw new FileUploadException("Could not read the uploaded file");
        }
        if (content.length == 0) {
            throw new EvidenceRejectedException(originalFilename + " is empty.");
        }
        if (content.length > maxFileBytes) {
            throw tooLarge(originalFilename);
        }
        if (!type.matches(content)) {
            log.warn("Rejected {}: content does not look like a .{} file", originalFilename, type.extension());
            throw new IllegalFileTypeException("File content does not match its extension");
        }
        return new ValidFile(type, content, sha256(content));
    }

    private EvidenceRejectedException tooLarge(String filename) {
        return new EvidenceRejectedException(
                filename + " is larger than " + DataSize.ofBytes(maxFileBytes).toMegabytes() + " MB.");
    }

    private void upload(String key, ValidFile file) {
        ObjectMetadata metadata = new ObjectMetadata();
        metadata.setContentType(file.type().contentType());
        metadata.setContentLength(file.content().length);
        PutObjectRequest request = new PutObjectRequest(bucketName, key, new ByteArrayInputStream(file.content()), metadata)
                .withStorageClass(StorageClass.Standard);
        try {
            log.info("Uploading evidence to S3: {} ({} bytes)", key, file.content().length);
            amazonS3.putObject(request);
        } catch (SdkClientException e) {
            log.error("Error while saving file to S3 bucket", e);
            throw new FileUploadException("Error while saving file to S3 bucket");
        }
    }

    private void deleteObjectQuietly(String key) {
        try {
            amazonS3.deleteObject(bucketName, key);
            log.info("Deleted evidence object {}", key);
        } catch (SdkClientException e) {
            log.error("Could not delete evidence object {}", key, e);
        }
    }

    private Evidence newEvidence(String key, ValidFile file) {
        Evidence evidence = new Evidence();
        evidence.setS3Key(key);
        evidence.setUrl("https://" + bucketName + ".s3.amazonaws.com/" + key);
        evidence.setSizeBytes(file.content().length);
        evidence.setContentHash(file.hash());
        return evidence;
    }

    private static String sha256(byte[] content) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(content));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is not available", e);
        }
    }

    private record ValidFile(FileType type, byte[] content, String hash) {
    }

    private enum FileType {
        JPEG("jpg", "image/jpeg", JPEG_SIGNATURE),
        PNG("png", "image/png", PNG_SIGNATURE),
        PDF("pdf", "application/pdf", PDF_SIGNATURE);

        private final String extension;
        private final String contentType;
        private final byte[] signature;

        FileType(String extension, String contentType, byte[] signature) {
            this.extension = extension;
            this.contentType = contentType;
            this.signature = signature;
        }

        static FileType fromExtension(String extension) {
            return switch (extension) {
                case "jpg", "jpeg" -> JPEG;
                case "png" -> PNG;
                case "pdf" -> PDF;
                default -> {
                    log.warn("Unsupported file type: {}", extension);
                    throw new IllegalFileTypeException("Unsupported file type");
                }
            };
        }

        boolean matches(byte[] content) {
            if (content.length < signature.length) {
                return false;
            }
            for (int i = 0; i < signature.length; i++) {
                if (content[i] != signature[i]) {
                    return false;
                }
            }
            return true;
        }

        String extension() {
            return extension;
        }

        String contentType() {
            return contentType;
        }
    }
}
