package lt.viko.bondarenko.controller;

import lombok.extern.slf4j.Slf4j;
import lt.viko.bondarenko.dto.report.request.CreateReportDto;
import lt.viko.bondarenko.entity.Evidence;
import lt.viko.bondarenko.service.EvidenceService;
import lt.viko.bondarenko.service.ReportService;
import lt.viko.bondarenko.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lt.viko.bondarenko.dto.report.response.ShortReportInfoDto;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/report")
@Tag(name = "Reports", description = "Requires User role")
@Slf4j
public class ReportController {

    public final UserService userService;
    public final ReportService reportService;
    public final EvidenceService evidenceService;

    @Operation(
            summary = "Submit a Report",
            description = "Allows users to submit reports with up to 3 attached files (which will be stored on S3), each file up to 2MB in size. " +
                    "Allowed file types: .jpeg, .jpg, .png, .pdf (the content is checked too). " +
                    "Uploads are refused when the evidence storage quota is full or uploads are disabled. " +
                    "Note: Swagger may not support multiple file attachments."
    )
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<String> createReport(@Valid @ModelAttribute CreateReportDto createReportDto) {
        String reporterEmail = SecurityContextHolder.getContext().getAuthentication().getName();

        long reporterId = userService.getUserIdByEmail(reporterEmail);
        long accusedId = userService.getUserIdByEmail(createReportDto.getAccused());
        log.info("Saving to s3");
        // reports without attachments are allowed: no files means no evidences, not an error
        List<MultipartFile> files = createReportDto.getEvidences() == null ? List.of() : createReportDto.getEvidences();
        List<Evidence> evidences = evidenceService.saveEvidences(files.stream().filter(file -> !file.isEmpty()).toList());
        log.info("Saved succsesfuly");
        try {
            reportService.createReport(reporterId, accusedId, createReportDto.getReportType(),
                    createReportDto.getDescription(), evidences);
        } catch (RuntimeException e) {
            evidenceService.deleteEvidences(evidences);
            throw e;
        }

        return ResponseEntity.ok("Report was created successfully");
    }

    @Operation(summary = "My reports", description = "Reports submitted by the signed-in user, newest first.")
    @GetMapping("/mine")
    public List<ShortReportInfoDto> getMyReports() {
        String reporterEmail = SecurityContextHolder.getContext().getAuthentication().getName();
        return reportService.getReportsOfReporter(userService.getUserIdByEmail(reporterEmail));
    }
}
