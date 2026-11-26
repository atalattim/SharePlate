package com.shareplate.service;

import com.shareplate.exception.BusinessException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.UUID;

@Service
public class StorageService {

    private static final long MAX_BYTES = 2L * 1024 * 1024; // 2 MB
    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
        "image/png", "image/jpeg", "image/jpg", "image/webp"
    );

    @Value("${app.storage.mode:local}")
    private String storageMode;

    @Value("${app.storage.local-dir:uploads}")
    private String localDir;

    @Value("${app.storage.s3.bucket:}")
    private String s3Bucket;

    @Value("${app.storage.s3.region:ap-south-1}")
    private String s3Region;

    @Value("${app.storage.s3.endpoint:}")
    private String s3Endpoint;

    @Value("${app.storage.s3.access-key:}")
    private String s3AccessKey;

    @Value("${app.storage.s3.secret-key:}")
    private String s3SecretKey;

    @Value("${app.storage.s3.public-base-url:}")
    private String s3PublicBaseUrl;

    public String storeImage(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return null;
        }
        if (file.getSize() > MAX_BYTES) {
            throw new BusinessException("Image file size must not exceed 2 MB.");
        }
        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_CONTENT_TYPES.contains(contentType.toLowerCase())) {
            throw new BusinessException("Only PNG, JPG, and WEBP images are permitted.");
        }
        String ext = switch (contentType.toLowerCase()) {
            case "image/png" -> ".png";
            case "image/webp" -> ".webp";
            default -> ".jpg";
        };
        String filename = UUID.randomUUID() + ext;

        if ("s3".equalsIgnoreCase(storageMode) && s3Bucket != null && !s3Bucket.isBlank()) {
            return uploadToS3(file, filename, contentType);
        }
        return saveLocally(file, filename);
    }

    private String saveLocally(MultipartFile file, String filename) {
        try {
            Path dir = Path.of(localDir).toAbsolutePath().normalize();
            Files.createDirectories(dir);
            Path target = dir.resolve(filename).normalize();
            if (!target.startsWith(dir)) {
                throw new BusinessException("Invalid upload path.");
            }
            Files.write(target, file.getBytes());
            return "/uploads/" + filename;
        } catch (IOException e) {
            throw new BusinessException("Failed to store uploaded image: " + e.getMessage());
        }
    }

    private String uploadToS3(MultipartFile file, String key, String contentType) {
        try {
            var builder = S3Client.builder()
                .region(Region.of(s3Region))
                .credentialsProvider(StaticCredentialsProvider.create(
                    AwsBasicCredentials.create(s3AccessKey, s3SecretKey)
                ));
            if (s3Endpoint != null && !s3Endpoint.isBlank()) {
                builder.endpointOverride(URI.create(s3Endpoint));
            }
            try (S3Client s3 = builder.build()) {
                PutObjectRequest req = PutObjectRequest.builder()
                    .bucket(s3Bucket)
                    .key("donations/" + key)
                    .contentType(contentType)
                    .build();
                s3.putObject(req, RequestBody.fromBytes(file.getBytes()));
            }
            if (s3PublicBaseUrl != null && !s3PublicBaseUrl.isBlank()) {
                String base = s3PublicBaseUrl.endsWith("/") ? s3PublicBaseUrl.substring(0, s3PublicBaseUrl.length() - 1) : s3PublicBaseUrl;
                return base + "/donations/" + key;
            }
            return "https://" + s3Bucket + ".s3." + s3Region + ".amazonaws.com/donations/" + key;
        } catch (IOException e) {
            throw new BusinessException("Failed to upload image to object storage: " + e.getMessage());
        }
    }
}
