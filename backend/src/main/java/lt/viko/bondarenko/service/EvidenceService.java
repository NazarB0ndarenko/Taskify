package lt.viko.bondarenko.service;

import lt.viko.bondarenko.entity.Evidence;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface EvidenceService extends EvidenceUrlResolver {

    List<Evidence> saveEvidences(List<MultipartFile> files);

    void deleteEvidences(List<Evidence> evidences);
}
