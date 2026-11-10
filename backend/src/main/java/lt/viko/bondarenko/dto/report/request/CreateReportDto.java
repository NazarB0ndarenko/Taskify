package lt.viko.bondarenko.dto.report.request;

import lt.viko.bondarenko.enums.report.ReportType;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Getter
@Setter
@AllArgsConstructor
public class CreateReportDto {

    @NotBlank(message = "Enter the email of the user you are reporting")
    @Email(message = "Invalid email format")
    private String accused;

    @NotNull(message = "Choose a report type")
    private ReportType reportType;

    @Size(max = 1000, message = "The description cannot exceed 1000 characters.")
    private String description;

    @Size(max = 3, message = "The evidences list cannot contain more than 3 files.")
    private List<MultipartFile> evidences;
}
