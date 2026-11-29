package lt.viko.bondarenko.mappper;

import lt.viko.bondarenko.dto.report.InternalReportDto;
import lt.viko.bondarenko.dto.report.response.ReportInfoDto;
import lt.viko.bondarenko.dto.report.response.ShortReportInfoDto;
import lt.viko.bondarenko.dto.user.response.IdNameDto;
import lt.viko.bondarenko.entity.Evidence;
import lt.viko.bondarenko.entity.Report;
import lt.viko.bondarenko.entity.User;
import lt.viko.bondarenko.service.EvidenceUrlResolver;
import org.mapstruct.Context;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

import java.util.List;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface ReportMapper {

    ShortReportInfoDto toShortReportInfoDto(Report report);

    @Mapping(target = "evidencesUrls", source = "evidences")
    ReportInfoDto toReportInfoDto(Report report, @Context EvidenceUrlResolver evidenceUrls);

    @Mapping(target = "accusedId", source = "accused.id")
    @Mapping(target = "accusedEmail", source = "accused.email")
    InternalReportDto toInternalReportDto(Report report);

    default IdNameDto toIdNameDto(User user) {
        if (user == null)
            return null;
        return new IdNameDto(user.getId(), user.getFirstName() + " " + user.getLastName());
    }

    default List<String> toEvidenceUrls(List<Evidence> evidences, @Context EvidenceUrlResolver evidenceUrls) {
        if (evidences == null || evidences.isEmpty())
            return List.of();
        return evidences.stream().map(evidenceUrls::accessUrl).toList();
    }
}
