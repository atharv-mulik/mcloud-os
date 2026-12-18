package com.mcloud.cad;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.model.CreateBucketRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.HeadBucketRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;
import software.amazon.awssdk.services.s3.presigner.model.PutObjectPresignRequest;

import java.net.URI;
import java.time.Duration;

@Service
public class S3StorageService {

    private final String bucket;
    private final String endpoint;
    private final S3Presigner presigner;
    private final S3Client s3Client;
    private volatile boolean bucketEnsured = false;

    public S3StorageService(
            @Value("${mcloud.s3.endpoint:http://localhost:9000}") String endpoint,
            @Value("${mcloud.s3.access-key:mcloud_minio}") String accessKey,
            @Value("${mcloud.s3.secret-key:mcloud_minio_secret}") String secretKey,
            @Value("${mcloud.s3.bucket:mcloud-files}") String bucket,
            @Value("${mcloud.s3.region:us-east-1}") String region) {
        this.bucket = bucket;
        this.endpoint = endpoint;
        var creds = StaticCredentialsProvider.create(AwsBasicCredentials.create(accessKey, secretKey));
        var s3Config = S3Configuration.builder().pathStyleAccessEnabled(true).build();

        this.s3Client = S3Client.builder()
                .endpointOverride(URI.create(endpoint))
                .region(Region.of(region))
                .credentialsProvider(creds)
                .serviceConfiguration(s3Config)
                .build();

        this.presigner = S3Presigner.builder()
                .endpointOverride(URI.create(endpoint))
                .region(Region.of(region))
                .credentialsProvider(creds)
                .serviceConfiguration(s3Config)
                .build();
    }

    private void ensureBucketExists() {
        if (bucketEnsured) return;
        try {
            s3Client.headBucket(HeadBucketRequest.builder().bucket(bucket).build());
            bucketEnsured = true;
        } catch (Exception ignored) {
            try {
                s3Client.createBucket(CreateBucketRequest.builder().bucket(bucket).build());
                bucketEnsured = true;
            } catch (Exception ignoredAgain) {
                // S3 storage may be offline during unit tests
            }
        }
    }

    public String presignUploadUrl(String s3Key, String contentType) {
        ensureBucketExists();
        try {
            PutObjectRequest putReq = PutObjectRequest.builder()
                    .bucket(bucket)
                    .key(s3Key)
                    .contentType(contentType != null ? contentType : "application/octet-stream")
                    .build();
            PutObjectPresignRequest presignReq = PutObjectPresignRequest.builder()
                    .signatureDuration(Duration.ofMinutes(15))
                    .putObjectRequest(putReq)
                    .build();
            return presigner.presignPutObject(presignReq).url().toString();
        } catch (Exception e) {
            return endpoint + "/" + bucket + "/" + s3Key;
        }
    }

    public String presignDownloadUrl(String s3Key) {
        ensureBucketExists();
        try {
            GetObjectRequest getReq = GetObjectRequest.builder()
                    .bucket(bucket)
                    .key(s3Key)
                    .build();
            GetObjectPresignRequest presignReq = GetObjectPresignRequest.builder()
                    .signatureDuration(Duration.ofMinutes(5))
                    .getObjectRequest(getReq)
                    .build();
            return presigner.presignGetObject(presignReq).url().toString();
        } catch (Exception e) {
            return endpoint + "/" + bucket + "/" + s3Key;
        }
    }
}
