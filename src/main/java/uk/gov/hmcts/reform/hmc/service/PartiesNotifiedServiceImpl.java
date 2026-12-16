package uk.gov.hmcts.reform.hmc.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uk.gov.hmcts.reform.hmc.data.HearingEntity;
import uk.gov.hmcts.reform.hmc.data.HearingResponseEntity;
import uk.gov.hmcts.reform.hmc.domain.model.HearingStatusAuditContext;
import uk.gov.hmcts.reform.hmc.exceptions.PartiesNotifiedBadRequestException;
import uk.gov.hmcts.reform.hmc.exceptions.PartiesNotifiedNotFoundException;
import uk.gov.hmcts.reform.hmc.model.partiesnotified.PartiesNotified;
import uk.gov.hmcts.reform.hmc.model.partiesnotified.PartiesNotifiedResponse;
import uk.gov.hmcts.reform.hmc.model.partiesnotified.PartiesNotifiedResponses;
import uk.gov.hmcts.reform.hmc.repository.HearingResponseRepository;
import uk.gov.hmcts.reform.hmc.service.common.HearingStatusAuditService;
import uk.gov.hmcts.reform.hmc.validator.HearingIdValidator;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import static uk.gov.hmcts.reform.hmc.constants.Constants.HMC;
import static uk.gov.hmcts.reform.hmc.constants.Constants.PUT_PARTIES_NOTIFIED;
import static uk.gov.hmcts.reform.hmc.constants.Constants.PUT_PARTIES_NOTIFIED_MULTIPLE_RESPONSES;
import static uk.gov.hmcts.reform.hmc.exceptions.ValidationError.PARTIES_NOTIFIED_ALREADY_SET;
import static uk.gov.hmcts.reform.hmc.exceptions.ValidationError.PARTIES_NOTIFIED_ID_NOT_FOUND;
import static uk.gov.hmcts.reform.hmc.exceptions.ValidationError.PARTIES_NOTIFIED_NO_SUCH_RESPONSE;

@Service
@Slf4j
public class PartiesNotifiedServiceImpl implements PartiesNotifiedService {

    private final HearingResponseRepository hearingResponseRepository;
    private final HearingIdValidator hearingIdValidator;
    private final HearingStatusAuditService hearingStatusAuditService;

    @Autowired
    public PartiesNotifiedServiceImpl(HearingResponseRepository hearingResponseRepository,
                                      HearingIdValidator hearingIdValidator,
                                      HearingStatusAuditService hearingStatusAuditService) {
        this.hearingResponseRepository = hearingResponseRepository;
        this.hearingIdValidator = hearingIdValidator;
        this.hearingStatusAuditService = hearingStatusAuditService;
    }

    @Override
    @Transactional
    public void putPartiesNotified(Long hearingId, Integer requestVersion,
                                   LocalDateTime receivedDateTime, PartiesNotified partiesNotified,
                                   String clientS2SToken) {
        hearingIdValidator.validateHearingId(hearingId, PARTIES_NOTIFIED_ID_NOT_FOUND);

        List<HearingResponseEntity> hearingResponseEntityList =
            hearingResponseRepository.getHearingResponse(hearingId, requestVersion, receivedDateTime);

        if (hearingResponseEntityList.isEmpty()) {
            throw new PartiesNotifiedNotFoundException(PARTIES_NOTIFIED_NO_SUCH_RESPONSE);
        } else if (hearingResponseEntityList.stream()
            .anyMatch(hearingResponse -> hearingResponse.getPartiesNotifiedDateTime() != null)) {
            throw new PartiesNotifiedBadRequestException(PARTIES_NOTIFIED_ALREADY_SET);
        } else {
            LocalDateTime currentDateTime = LocalDateTime.now();
            hearingResponseEntityList.forEach(hearingResponse -> {
                hearingResponse.setPartiesNotifiedDateTime(currentDateTime);
                hearingResponse.setServiceData(partiesNotified.getServiceData());
            });
            hearingResponseRepository.saveAll(hearingResponseEntityList);

            HearingEntity hearingEntity = hearingResponseEntityList.getFirst().getHearing();

            if (hearingResponseEntityList.size() > 1) {
                logAndAuditUpdateOfMultipleResponses(hearingEntity,
                                                     hearingId,
                                                     requestVersion,
                                                     receivedDateTime,
                                                     clientS2SToken);
            }

            HearingStatusAuditContext hearingStatusAuditContext =
                HearingStatusAuditContext.builder()
                    .hearingEntity(hearingEntity)
                    .hearingEvent(PUT_PARTIES_NOTIFIED)
                    .source(clientS2SToken)
                    .target(HMC)
                    .useCurrentTimestamp(false)
                    .build();
            hearingStatusAuditService.saveAuditTriageDetailsWithUpdatedDateOrCurrentDate(hearingStatusAuditContext);
        }
    }

    /**
     * get parties notified.
     *
     * @param hearingId hearing id
     * @return list partiesNotified
     */
    @Override
    public PartiesNotifiedResponses getPartiesNotified(Long hearingId) {
        hearingIdValidator.validateHearingId(hearingId, PARTIES_NOTIFIED_ID_NOT_FOUND);
        List<HearingResponseEntity> entities = hearingResponseRepository.getPartiesNotified(hearingId);
        if (entities.isEmpty()) {
            log.debug("No partiesNotified found for hearingId {}", hearingId);
        } else {
            HearingResponseEntity entity = entities.getFirst();
            log.debug("hearingId {}, partiesNotified {}", hearingId,
                     entity.getHearingResponseId()
            );
        }
        List<PartiesNotifiedResponse> partiesNotified = new ArrayList<>();
        entities.forEach(e -> {
            PartiesNotifiedResponse response = new PartiesNotifiedResponse();
            response.setResponseReceivedDateTime(e.getRequestTimeStamp());
            response.setRequestVersion(e.getRequestVersion());
            response.setPartiesNotified(e.getPartiesNotifiedDateTime());
            response.setServiceData(e.getServiceData());
            partiesNotified.add(response);
        });
        PartiesNotifiedResponses responses = new PartiesNotifiedResponses();
        sortPartiesNotifiedResponse(partiesNotified);
        responses.setResponses(partiesNotified);
        responses.setHearingID(hearingId.toString());
        return responses;
    }

    private static void sortPartiesNotifiedResponse(List<PartiesNotifiedResponse> partiesNotified) {
        partiesNotified.sort(Comparator
                                 .comparing(PartiesNotifiedResponse::getRequestVersion).reversed()
                                 .thenComparing(Comparator.comparing(
                                     PartiesNotifiedResponse::getResponseReceivedDateTime).reversed()));
    }

    private void logAndAuditUpdateOfMultipleResponses(HearingEntity hearing,
                                                      Long hearingId,
                                                      Integer requestVersion,
                                                      LocalDateTime receivedDateTime,
                                                      String clientS2SToken) {

        log.info("partiesNotifiedDateTime updated on multiple responses for "
                     + "hearing {}, requestVersion {}, receivedDateTime {}",
                 hearingId,
                 requestVersion,
                 receivedDateTime);

        String otherInfo = """
            {
                "requestVersion": %s,
                "receivedDateTime": "%s"
            }""".formatted(requestVersion, receivedDateTime);
        JsonNode otherInfoJson = convertToJsonNode(otherInfo);

        HearingStatusAuditContext hearingStatusAuditContext =
            HearingStatusAuditContext.builder()
                .hearingEntity(hearing)
                .hearingEvent(PUT_PARTIES_NOTIFIED_MULTIPLE_RESPONSES)
                .source(clientS2SToken)
                .target(HMC)
                .useCurrentTimestamp(false)
                .otherInfo(otherInfoJson)
                .build();

        hearingStatusAuditService.saveAuditTriageDetailsWithUpdatedDateOrCurrentDate(hearingStatusAuditContext);
    }

    private JsonNode convertToJsonNode(String text) {
        try {
            return new ObjectMapper().readTree(text);
        } catch (JsonProcessingException e) {
            log.error("Unable to convert text '{}' to JsonNode", text);
            return null;
        }
    }
}
