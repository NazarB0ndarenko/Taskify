package lt.viko.bondarenko.service;

import lt.viko.bondarenko.entity.Evidence;

@FunctionalInterface
public interface EvidenceUrlResolver {

    String accessUrl(Evidence evidence);
}
