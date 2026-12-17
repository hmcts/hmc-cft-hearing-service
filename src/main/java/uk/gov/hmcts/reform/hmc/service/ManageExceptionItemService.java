package uk.gov.hmcts.reform.hmc.service;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import uk.gov.hmcts.reform.hmc.data.HearingEntity;
import uk.gov.hmcts.reform.hmc.domain.model.HearingStatusAuditContext;
import uk.gov.hmcts.reform.hmc.domain.model.enums.HearingStatus;
import uk.gov.hmcts.reform.hmc.domain.model.enums.ManageRequestAction;
import uk.gov.hmcts.reform.hmc.model.SupportRequest;
import uk.gov.hmcts.reform.hmc.repository.HearingRepository;
import uk.gov.hmcts.reform.hmc.service.common.HearingStatusAuditService;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import static uk.gov.hmcts.reform.hmc.constants.Constants.HMC;
import static uk.gov.hmcts.reform.hmc.constants.Constants.MANAGE_EXCEPTION_AUDIT_EVENT;
import static uk.gov.hmcts.reform.hmc.domain.model.enums.HearingStatus.ADJOURNED;
import static uk.gov.hmcts.reform.hmc.domain.model.enums.HearingStatus.COMPLETED;

@Service
@Slf4j
public class ManageExceptionItemService {

    private final HearingRepository hearingRepository;
    private final HearingStatusAuditService hearingStatusAuditService;

    public ManageExceptionItemService(HearingRepository hearingRepository,
                                      HearingStatusAuditService hearingStatusAuditService) {
        this.hearingRepository = hearingRepository;
        this.hearingStatusAuditService = hearingStatusAuditService;
    }

    @Transactional(readOnly = true)
    public List<HearingEntity> getHearingsWithManageExceptionDetails(List<Long> hearingIds,
                                                                     List<SupportRequest> supportRequests) {
        List<HearingEntity> hearings = hearingRepository.getHearings(hearingIds);
        Map<String, SupportRequest> supportRequestsByHearingId = supportRequests.stream()
            .collect(Collectors.toMap(SupportRequest::getHearingId, request -> request));
        hearings.forEach(hearing -> {
            hearing.getCaseHearingRequests().size();
            SupportRequest supportRequest = supportRequestsByHearingId.get(String.valueOf(hearing.getId()));
            if (needsHearingResponses(hearing, supportRequest)) {
                hearing.getHearingResponses().size();
            }
        });
        return hearings;
    }

    private boolean needsHearingResponses(HearingEntity hearing, SupportRequest request) {
        return request != null
            && ManageRequestAction.FINAL_STATE_TRANSITION.label.equals(request.getAction())
            && (ADJOURNED.name().equals(request.getState()) || COMPLETED.name().equals(request.getState()))
            && HearingStatus.EXCEPTION.name().equals(hearing.getStatus())
            && Objects.equals(request.getCaseRef(), hearing.getLatestCaseReferenceNumber());
    }

    @Transactional
    public <T> T executeInTransaction(Supplier<T> itemProcessing) {
        return itemProcessing.get();
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public <T> T executeInNewTransaction(Supplier<T> work) {
        return work.get();
    }

    @Transactional
    public void updateAndAudit(HearingEntity entity, String newStatus, String serviceName, JsonNode otherInfo) {
        entity.setStatus(newStatus);
        entity.setErrorCode(null);
        entity.setErrorDescription(null);
        LocalDateTime updatedDateTime = LocalDateTime.now();
        entity.setUpdatedDateTime(updatedDateTime);
        int updatedHearings = hearingRepository.updateManageExceptionState(entity.getId(), newStatus, updatedDateTime);
        if (updatedHearings != 1) {
            throw new IllegalStateException("Could not update hearing " + entity.getId());
        }
        log.info("Hearing ID: {} updated to status: {}", entity.getId(), newStatus);

        HearingStatusAuditContext context = HearingStatusAuditContext.builder()
            .hearingEntity(entity)
            .hearingEvent(MANAGE_EXCEPTION_AUDIT_EVENT)
            .source(serviceName)
            .target(HMC)
            .useCurrentTimestamp(true)
            .otherInfo(otherInfo)
            .build();
        hearingStatusAuditService.saveAuditTriageDetailsForSupportTools(context);
    }
}
