package de.campusshop.dispatch.repository;


import de.campusshop.dispatch.config.DispatchProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.junit.jupiter.MockitoExtension;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Optional;

import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;
import static org.assertj.core.api.AssertionsForClassTypes.not;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class S3ManifestArchiveTest {
    private String bucket;
    private S3Client s3;
    private S3ManifestArchive archive;

    @BeforeEach
    public void setup() {
        s3 = mock(S3Client.class);
        bucket = "test_bucket";
        DispatchProperties testProperties = new DispatchProperties(
                new DispatchProperties.Archive(bucket),
                null,
                null
        );

        archive =  new S3ManifestArchive(s3, testProperties);
    }

    @Test
    public void fetchFailNormal() {
        String key = "non-existent-key";
        Optional<byte[]> testResponse = archive.fetch(key);
        assertEquals(Optional.empty(), testResponse);
    }

    @Test
    public void fetchPass(){
        String key = "non-existent-key";
        GetObjectResponse testGetResponse = GetObjectResponse.builder()
                .acceptRanges("bytes")
                .lastModified(Instant.now())
                .contentLength(38l)
                .eTag("fab88ab08ad0dsadsadsad30c7320bb8")
                .contentType("text/plain")
                .serverSideEncryption("AES256")
                .metadata(new HashMap<>())
                .build();

        byte[] responseBytes = "0x546869732069732066726fasdbnjasnfjfnsafa4b726973686e61".getBytes(StandardCharsets.UTF_8);
        ResponseBytes<GetObjectResponse> getObjectResponseResponseBytes = ResponseBytes.fromByteArray(testGetResponse, responseBytes);

        when( s3.getObjectAsBytes(any(GetObjectRequest.class))).thenReturn(getObjectResponseResponseBytes);

        Optional<byte[]> testReturn = archive.fetch(key);
        assertTrue(testReturn.isPresent());
    }

    @Test
    public void removeFail(){
        String key = "non-existent-key";
        DeleteObjectRequest testReq = DeleteObjectRequest.builder().bucket(bucket).key(key).build();
        when(s3.deleteObject(testReq)).thenThrow(RuntimeException.class);
        assertThatThrownBy(() -> archive.remove(key)).isInstanceOf(RuntimeException.class);
    }

    @Test
    public void put() throws IOException {
        byte[] testManifest = """
                {
                  "manifestNo": "4b1d2c3e-5f60-4a71-8b92-a3b4c5d6e7f8",
                  "carrier": { "carrierId": "{{carrierId}}", "name": "Campus Couriers", "contactEmail": "ops@campus-couriers.example" },
                  "dispatchDate": "2026-11-20",
                  "originWarehouse": "EDI-01",
                  "parcels": [
                    { "tariffCode": "TRF-1", "weightKg": 2.5 },
                    { "tariffCode": "TRF-2", "weightKg": 0.8 }
                  ],
                  "carrierInternalNotes": "must be preserved in the archived manifest"
                }
                """.getBytes(StandardCharsets.UTF_8);

        archive.archive("some-random-key", testManifest);

        var requestCaptor = ArgumentCaptor.forClass(PutObjectRequest.class);
        var bodyCaptor = ArgumentCaptor.forClass(RequestBody.class);

        verify(s3).putObject(requestCaptor.capture(), bodyCaptor.capture());

        PutObjectRequest testReq = requestCaptor.getValue();

        assertEquals("test_bucket", testReq.bucket());
        assertEquals("some-random-key", testReq.key());
        assertEquals("application/json", testReq.contentType());

         try (InputStream stream = bodyCaptor.getValue().contentStreamProvider().newStream()){
             //assertThat(stream.readAllBytes()).containsExactly(testManifest);
             assertArrayEquals(testManifest, stream.readAllBytes());
         }
    }
}
