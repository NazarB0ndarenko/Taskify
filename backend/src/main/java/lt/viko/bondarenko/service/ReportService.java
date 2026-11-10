package lt.viko.bondarenko.service;

import lt.viko.bondarenko.dto.report.InternalReportDto;
import lt.viko.bondarenko.dto.report.response.ReportInfoDto;
import lt.viko.bondarenko.dto.report.request.ReportSearchDto;
import lt.viko.bondarenko.dto.report.response.ShortReportInfoDto;
import lt.viko.bondarenko.entity.Evidence;
import lt.viko.bondarenko.enums.report.ReportStatus;
import lt.viko.bondarenko.enums.report.ReportType;

import java.util.List;

public interface ReportService {

    void createReport(long reporterId, long accusedId, ReportType reportType, String description,
            List<Evidence> evidences);

    /** Reports submitted by the given user, newest first. */
    List<ShortReportInfoDto> getReportsOfReporter(long reporterId);

    List<ShortReportInfoDto> getReports(ReportSearchDto reportSearchDto);

    ReportInfoDto getReportDetail(long reportId);

    InternalReportDto accusedIdAndReportReason(long reportId);

    void updateReportInfo(long reportId, ReportStatus reportStatus);
}
