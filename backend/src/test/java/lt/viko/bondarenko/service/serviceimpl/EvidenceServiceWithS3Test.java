package lt.viko.bondarenko.service.serviceimpl;

import com.amazonaws.HttpMethod;
import com.amazonaws.SdkClientException;
import com.amazonaws.services.s3.AmazonS3;
import com.amazonaws.services.s3.model.PutObjectRequest;
import lt.viko.bondarenko.entity.Evidence;
import lt.viko.bondarenko.exception.EvidenceRejectedException;
import lt.viko.bondarenko.exception.FileUploadException;
import lt.viko.bondarenko.exception.IllegalFileNameException;
import lt.viko.bondarenko.exception.IllegalFileTypeException;
import lt.viko.bondarenko.repository.EvidenceRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.util.unit.DataSize;
import org.springframework.web.multipart.MultipartFile;

import java.net.URL;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyIterable;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class EvidenceServiceWithS3Test {

    private static final String BUCKET = "test-bucket";
    private static final long MAX_OBJECTS = 1000;
    private static final byte[] PNG_HEADER = { (byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n' };
    private static final byte[] JPEG_HEADER = { (byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0 };
    private static final byte[] PDF_HEADER = "%PDF-1.7\n".getBytes();

    @Mock
    private EvidenceRepository evidenceRepository;
    @Mock
    private AmazonS3 amazonS3;

    private EvidenceServiceWithS3 service;

    @BeforeEach
    void setUp() {
        service = service(DataSize.ofMegabytes(2), DataSize.ofMegabytes(100), true);
        when(evidenceRepository.findFirstByContentHashAndS3KeyIsNotNull(anyString())).thenReturn(Optional.empty());
        when(evidenceRepository.sumStoredBytes()).thenReturn(0L);
        when(evidenceRepository.countStoredObjects()).thenReturn(0L);
        when(evidenceRepository.saveAll(anyIterable())).thenAnswer(invocation -> invocation.getArgument(0));
    }

    private EvidenceServiceWithS3 service(DataSize maxFile, DataSize maxTotal, boolean enabled) {
        return new EvidenceServiceWithS3(evidenceRepository, amazonS3, BUCKET, maxFile, maxTotal, MAX_OBJECTS,
                enabled, Duration.ofMinutes(15));
    }

    private static MultipartFile file(String name, byte[] header, int totalSize) {
        byte[] content = Arrays.copyOf(header, totalSize);
        content[totalSize - 1] = (byte) name.hashCode();
        return new MockMultipartFile("evidences", name, "application/octet-stream", content);
    }

    @Test
    void acceptsPngJpegAndPdf_andUploadsWithTheRightContentType() {
        List<Evidence> saved = service.saveEvidences(List.of(
                file("a.png", PNG_HEADER, 100), file("b.JPEG", JPEG_HEADER, 100), file("c.pdf", PDF_HEADER, 100)));

        assertThat(saved).hasSize(3);
        assertThat(saved).allSatisfy(e -> {
            assertThat(e.getS3Key()).isNotNull();
            assertThat(e.getSizeBytes()).isEqualTo(100);
            assertThat(e.getContentHash()).hasSize(64);
        });
        ArgumentCaptor<PutObjectRequest> puts = ArgumentCaptor.forClass(PutObjectRequest.class);
        verify(amazonS3, times(3)).putObject(puts.capture());
        assertThat(puts.getAllValues()).extracting(r -> r.getMetadata().getContentType())
                .containsExactly("image/png", "image/jpeg", "application/pdf");
        assertThat(puts.getAllValues()).extracting(PutObjectRequest::getKey)
                .allSatisfy(key -> assertThat(key).matches("[0-9a-f-]{36}\\.(png|jpg|pdf)"));
        assertThat(puts.getAllValues()).allSatisfy(r -> assertThat(r.getAccessControlList()).isNull());
    }

    @Test
    void rejectsUnsupportedExtension_withoutAnyS3Request() {
        assertThatThrownBy(() -> service.saveEvidences(List.of(file("run.exe", PNG_HEADER, 100))))
                .isInstanceOf(IllegalFileTypeException.class);
        verifyNoInteractions(amazonS3);
    }

    @Test
    void rejectsContentThatDoesNotMatchTheExtension() {
        // an HTML file renamed to .png
        MultipartFile fake = new MockMultipartFile("evidences", "fake.png", "image/png", "<html></html>".getBytes());

        assertThatThrownBy(() -> service.saveEvidences(List.of(fake))).isInstanceOf(IllegalFileTypeException.class);
        verifyNoInteractions(amazonS3);
    }

    @Test
    void rejectsFileWithoutExtension() {
        MultipartFile noExtension = new MockMultipartFile("evidences", "screenshot", "image/png", PNG_HEADER);

        assertThatThrownBy(() -> service.saveEvidences(List.of(noExtension)))
                .isInstanceOf(IllegalFileNameException.class);
        verifyNoInteractions(amazonS3);
    }

    @Test
    void acceptsFileOfExactlyTheMaximumSize() {
        service.saveEvidences(List.of(file("max.png", PNG_HEADER, (int) DataSize.ofMegabytes(2).toBytes())));

        verify(amazonS3).putObject(any(PutObjectRequest.class));
    }

    @Test
    void rejectsFileLargerThanTwoMegabytes_withoutAnyS3Request() {
        MultipartFile big = file("big.png", PNG_HEADER, (int) DataSize.ofMegabytes(2).toBytes() + 1);

        assertThatThrownBy(() -> service.saveEvidences(List.of(big)))
                .isInstanceOf(EvidenceRejectedException.class)
                .hasMessage("big.png is larger than 2 MB.");
        verifyNoInteractions(amazonS3);
    }

    @Test
    void oneInvalidFile_rejectsTheWholeRequestBeforeAnythingIsUploaded() {
        List<MultipartFile> files = List.of(file("ok.png", PNG_HEADER, 100), file("bad.gif", PNG_HEADER, 100));

        assertThatThrownBy(() -> service.saveEvidences(files)).isInstanceOf(IllegalFileTypeException.class);
        verifyNoInteractions(amazonS3);
        verify(evidenceRepository, never()).saveAll(anyIterable());
    }

    @Test
    void rejectsUploadThatWouldExceedTheTotalQuota() {
        when(evidenceRepository.sumStoredBytes()).thenReturn(DataSize.ofMegabytes(100).toBytes() - 50);

        assertThatThrownBy(() -> service.saveEvidences(List.of(file("a.png", PNG_HEADER, 100))))
                .isInstanceOf(EvidenceRejectedException.class)
                .hasMessageContaining("storage is full");
        verifyNoInteractions(amazonS3);
    }

    @Test
    void acceptsUploadThatFillsTheQuotaExactly() {
        when(evidenceRepository.sumStoredBytes()).thenReturn(DataSize.ofMegabytes(100).toBytes() - 100);

        service.saveEvidences(List.of(file("a.png", PNG_HEADER, 100)));

        verify(amazonS3).putObject(any(PutObjectRequest.class));
    }

    @Test
    void quotaCountsAllFilesOfTheRequest() {
        service = service(DataSize.ofMegabytes(2), DataSize.ofBytes(250), true);

        assertThatThrownBy(() -> service.saveEvidences(List.of(
                file("a.png", PNG_HEADER, 100), file("b.png", PNG_HEADER, 100), file("c.png", PNG_HEADER, 100))))
                .isInstanceOf(EvidenceRejectedException.class);
        verifyNoInteractions(amazonS3);
    }

    @Test
    void rejectsUploadWhenTheObjectLimitIsReached_evenForTinyFiles() {
        when(evidenceRepository.countStoredObjects()).thenReturn(MAX_OBJECTS);

        assertThatThrownBy(() -> service.saveEvidences(List.of(file("tiny.png", PNG_HEADER, 20))))
                .isInstanceOf(EvidenceRejectedException.class)
                .hasMessageContaining("storage is full");
        verifyNoInteractions(amazonS3);
    }

    @Test
    void disabledUploads_rejectFilesWithoutAnyS3Request() {
        service = service(DataSize.ofMegabytes(2), DataSize.ofMegabytes(100), false);

        assertThatThrownBy(() -> service.saveEvidences(List.of(file("a.png", PNG_HEADER, 100))))
                .isInstanceOf(EvidenceRejectedException.class)
                .hasMessageContaining("disabled");
        verifyNoInteractions(amazonS3);
    }

    @Test
    void noFiles_doNothing() {
        assertThat(service.saveEvidences(List.of())).isEmpty();
        verifyNoInteractions(amazonS3, evidenceRepository);
    }

    @Test
    void fileThatIsAlreadyStored_isReusedInsteadOfUploaded() {
        Evidence stored = new Evidence();
        stored.setS3Key("existing.png");
        when(evidenceRepository.findFirstByContentHashAndS3KeyIsNotNull(anyString())).thenReturn(Optional.of(stored));
        when(evidenceRepository.sumStoredBytes()).thenReturn(DataSize.ofMegabytes(100).toBytes());

        List<Evidence> saved = service.saveEvidences(List.of(file("again.png", PNG_HEADER, 100)));

        assertThat(saved).singleElement().satisfies(e -> assertThat(e.getS3Key()).isEqualTo("existing.png"));
        verify(amazonS3, never()).putObject(any(PutObjectRequest.class));
    }

    @Test
    void sameFileTwiceInOneRequest_isUploadedOnce() {
        MultipartFile one = file("a.png", PNG_HEADER, 100);
        MultipartFile copy = file("a.png", PNG_HEADER, 100);

        List<Evidence> saved = service.saveEvidences(List.of(one, copy));

        assertThat(saved).hasSize(2);
        assertThat(saved.get(0).getS3Key()).isEqualTo(saved.get(1).getS3Key());
        verify(amazonS3, times(1)).putObject(any(PutObjectRequest.class));
    }

    @Test
    void failedUpload_removesTheObjectsAlreadyUploadedByTheSameRequest() {
        when(amazonS3.putObject(any(PutObjectRequest.class)))
                .thenReturn(null)
                .thenThrow(new SdkClientException("network"));

        assertThatThrownBy(() -> service.saveEvidences(List.of(
                file("a.png", PNG_HEADER, 100), file("b.png", PNG_HEADER, 100))))
                .isInstanceOf(FileUploadException.class);

        verify(amazonS3, times(1)).deleteObject(eq(BUCKET), anyString());
        verify(evidenceRepository, never()).saveAll(anyIterable());
    }

    @Test
    void deleteEvidences_removesObjectsNoLongerReferenced() {
        Evidence onlyHere = evidence("only.png");
        Evidence shared = evidence("shared.png");
        Evidence external = new Evidence();
        external.setUrl("https://example.com/x.png");
        when(evidenceRepository.existsByS3Key("only.png")).thenReturn(false);
        when(evidenceRepository.existsByS3Key("shared.png")).thenReturn(true);

        service.deleteEvidences(List.of(onlyHere, shared, external));

        verify(evidenceRepository).deleteAll(List.of(onlyHere, shared, external));
        verify(amazonS3).deleteObject(BUCKET, "only.png");
        verify(amazonS3, never()).deleteObject(BUCKET, "shared.png");
    }

    @Test
    void deleteFailureInS3_doesNotBreakTheApplication() {
        doThrow(new SdkClientException("network")).when(amazonS3).deleteObject(anyString(), anyString());

        service.deleteEvidences(List.of(evidence("only.png")));

        verify(evidenceRepository).deleteAll(any());
    }

    @Test
    void bucketObjectsGetPresignedLinks_otherLinksStayAsTheyAre() throws Exception {
        when(amazonS3.generatePresignedUrl(eq(BUCKET), eq("a.png"), any(), eq(HttpMethod.GET)))
                .thenReturn(new URL("https://test-bucket.s3.amazonaws.com/a.png?X-Amz-Signature=abc"));
        Evidence external = new Evidence();
        external.setUrl("https://example.com/x.png");

        assertThat(service.accessUrl(evidence("a.png"))).contains("X-Amz-Signature");
        assertThat(service.accessUrl(external)).isEqualTo("https://example.com/x.png");
        verify(amazonS3, never()).getObject(anyString(), anyString());
    }

    private static Evidence evidence(String key) {
        Evidence evidence = new Evidence();
        evidence.setS3Key(key);
        evidence.setUrl("https://" + BUCKET + ".s3.amazonaws.com/" + key);
        return evidence;
    }
}
