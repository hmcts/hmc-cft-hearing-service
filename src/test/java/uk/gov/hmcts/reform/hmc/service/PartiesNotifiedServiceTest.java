package uk.gov.hmcts.reform.hmc.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import uk.gov.hmcts.reform.hmc.PartiesNotifiedCommonGeneration;
import uk.gov.hmcts.reform.hmc.data.HearingResponseEntity;
import uk.gov.hmcts.reform.hmc.domain.model.HearingStatusAuditContext;
import uk.gov.hmcts.reform.hmc.exceptions.BadRequestException;
import uk.gov.hmcts.reform.hmc.exceptions.HearingNotFoundException;
import uk.gov.hmcts.reform.hmc.exceptions.PartiesNotifiedBadRequestException;
import uk.gov.hmcts.reform.hmc.exceptions.PartiesNotifiedNotFoundException;
import uk.gov.hmcts.reform.hmc.model.partiesnotified.PartiesNotified;
import uk.gov.hmcts.reform.hmc.model.partiesnotified.PartiesNotifiedResponse;
import uk.gov.hmcts.reform.hmc.model.partiesnotified.PartiesNotifiedResponses;
import uk.gov.hmcts.reform.hmc.repository.ActualHearingDayRepository;
import uk.gov.hmcts.reform.hmc.repository.ActualHearingRepository;
import uk.gov.hmcts.reform.hmc.repository.HearingRepository;
import uk.gov.hmcts.reform.hmc.repository.HearingResponseRepository;
import uk.gov.hmcts.reform.hmc.service.common.HearingStatusAuditService;
import uk.gov.hmcts.reform.hmc.utils.TestingUtil;
import uk.gov.hmcts.reform.hmc.validator.HearingIdValidator;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Named.named;
import static org.junit.jupiter.params.provider.Arguments.arguments;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static uk.gov.hmcts.reform.hmc.constants.Constants.HMC;
import static uk.gov.hmcts.reform.hmc.constants.Constants.PUT_PARTIES_NOTIFIED;
import static uk.gov.hmcts.reform.hmc.constants.Constants.PUT_PARTIES_NOTIFIED_MULTIPLE_RESPONSES;
import static uk.gov.hmcts.reform.hmc.exceptions.ValidationError.INVALID_HEARING_ID_DETAILS;
import static uk.gov.hmcts.reform.hmc.exceptions.ValidationError.PARTIES_NOTIFIED_NO_SUCH_RESPONSE;

@ExtendWith(MockitoExtension.class)
class PartiesNotifiedServiceTest extends PartiesNotifiedCommonGeneration {

    @InjectMocks
    private PartiesNotifiedServiceImpl partiesNotifiedService;

    @Mock
    HearingRepository hearingRepository;

    @Mock
    ActualHearingRepository actualHearingRepository;

    @Mock
    ActualHearingDayRepository actualHearingDayRepository;

    @Mock
    HearingResponseRepository hearingResponseRepository;

    private HearingIdValidator hearingIdValidator;

    @Mock
    private HearingStatusAuditService hearingStatusAuditService;

    private static final String CLIENT_S2S_TOKEN = "s2s_token";

    @BeforeEach
    void setUp() {
        hearingIdValidator = new HearingIdValidator(hearingRepository,
                actualHearingRepository, actualHearingDayRepository);
        partiesNotifiedService =
            new PartiesNotifiedServiceImpl(hearingResponseRepository,
                                           hearingIdValidator,
                                           hearingStatusAuditService);
    }

    @Nested
    @DisplayName("PutPartiesNotified")
    class PutPartiesNotified {

        private static final Long PUT_HEARING_ID = 2000000000L;

        @Captor
        ArgumentCaptor<List<HearingResponseEntity>> hearingResponseListCaptor;

        @Captor
        ArgumentCaptor<HearingStatusAuditContext> hearingStatusAuditContextCaptor;

        @Test
        void shouldUpdateHearingResponse() throws JsonProcessingException {
            JsonNode jsonNode = new ObjectMapper().readTree("{\"query\": {\"match\": \"blah blah\"}}");
            PartiesNotified partiesNotified = generatePartiesNotified(jsonNode);

            final LocalDateTime receivedDateTime = LocalDateTime.now();
            when(hearingRepository.existsById(PUT_HEARING_ID)).thenReturn(true);
            when(hearingResponseRepository.getHearingResponse(PUT_HEARING_ID, 1, receivedDateTime))
                .thenReturn(List.of(generateHearingResponseEntity(receivedDateTime, null)));

            partiesNotifiedService
                .putPartiesNotified(PUT_HEARING_ID, 1, receivedDateTime, partiesNotified, CLIENT_S2S_TOKEN);

            verify(hearingRepository).existsById(PUT_HEARING_ID);
            verify(hearingResponseRepository).getHearingResponse(PUT_HEARING_ID, 1, receivedDateTime);

            verify(hearingResponseRepository).saveAll(hearingResponseListCaptor.capture());

            List<HearingResponseEntity> hearingResponseList = hearingResponseListCaptor.getValue();
            assertNotNull(hearingResponseList, "Saved hearing response list should not be null");
            assertEquals(1, hearingResponseList.size(), "Unexpected number of hearing responses saved");
            HearingResponseEntity hearingResponse = hearingResponseList.getFirst();
            assertHearingResponse(hearingResponse, jsonNode);

            verify(hearingStatusAuditService)
                .saveAuditTriageDetailsWithUpdatedDateOrCurrentDate(hearingStatusAuditContextCaptor.capture());

            HearingStatusAuditContext hearingStatusAuditContext = hearingStatusAuditContextCaptor.getValue();
            assertHearingStatusAuditContext(hearingStatusAuditContext, PUT_PARTIES_NOTIFIED, null);
        }

        @Test
        void shouldUpdateMultipleHearingResponses() throws JsonProcessingException {
            JsonNode jsonNode = new ObjectMapper().readTree("{\"query\": {\"match\": \"blah blah\"}}");
            PartiesNotified partiesNotified = generatePartiesNotified(jsonNode);

            final LocalDateTime receivedDateTime = LocalDateTime.now();
            when(hearingRepository.existsById(PUT_HEARING_ID)).thenReturn(true);
            when(hearingResponseRepository.getHearingResponse(PUT_HEARING_ID, 1, receivedDateTime))
                .thenReturn(List.of(generateHearingResponseEntity(receivedDateTime, null),
                                    generateHearingResponseEntity(receivedDateTime, null)));

            partiesNotifiedService
                .putPartiesNotified(PUT_HEARING_ID, 1, receivedDateTime, partiesNotified, CLIENT_S2S_TOKEN);

            verify(hearingRepository).existsById(PUT_HEARING_ID);
            verify(hearingResponseRepository).getHearingResponse(PUT_HEARING_ID, 1, receivedDateTime);

            verify(hearingResponseRepository).saveAll(hearingResponseListCaptor.capture());

            List<HearingResponseEntity> hearingResponseList = hearingResponseListCaptor.getValue();
            assertNotNull(hearingResponseList, "Saved hearing response list should not be null");
            assertEquals(2, hearingResponseList.size(), "Unexpected number of hearing responses saved");
            hearingResponseList.forEach(hearingResponse -> assertHearingResponse(hearingResponse, jsonNode));

            verify(hearingStatusAuditService, times(2))
                .saveAuditTriageDetailsWithUpdatedDateOrCurrentDate(hearingStatusAuditContextCaptor.capture());

            List<HearingStatusAuditContext> hearingStatusAuditContextList =
                hearingStatusAuditContextCaptor.getAllValues();
            assertNotNull(hearingStatusAuditContextList, "Hearing status audit context list should not be null");
            assertEquals(2, hearingStatusAuditContextList.size(), "Unexpected number of hearing status audit contexts");

            String otherInfo = """
                {
                    "requestVersion": %s,
                    "receivedDateTime": "%s"
                }""".formatted(1, receivedDateTime);
            JsonNode expectedOtherInfo = new ObjectMapper().readTree(otherInfo);
            assertHearingStatusAuditContext(hearingStatusAuditContextList.getFirst(),
                                            PUT_PARTIES_NOTIFIED_MULTIPLE_RESPONSES,
                                            expectedOtherInfo);
            assertHearingStatusAuditContext(hearingStatusAuditContextList.get(1),
                                            PUT_PARTIES_NOTIFIED,
                                            null);
        }

        @Test
        void convertToJsonNodeShouldReturnNullForNonJsonText() {
            JsonNode jsonNode =
                ReflectionTestUtils.invokeMethod(partiesNotifiedService, "convertToJsonNode", "Non-Json text");
            assertNull(jsonNode, "JsonNode should be null");
        }

        @ParameterizedTest
        @ValueSource(longs = {1000000000L})
        @NullSource
        void shouldFailWithInvalidHearingId(Long hearingId) throws JsonProcessingException {
            JsonNode jsonNode = new ObjectMapper().readTree("{\"query\": {\"match\": \"blah blah\"}}");
            PartiesNotified partiesNotified = generatePartiesNotified(jsonNode);

            LocalDateTime dateTime = LocalDateTime.now();
            Exception exception = assertThrows(BadRequestException.class, () ->
                partiesNotifiedService.putPartiesNotified(hearingId, 1, dateTime, partiesNotified, CLIENT_S2S_TOKEN));

            assertEquals(INVALID_HEARING_ID_DETAILS, exception.getMessage());

            verify(hearingRepository, times(0)).existsById(hearingId);
            verify(hearingResponseRepository, times(0))
                .getHearingResponse(anyLong(), anyInt(), any(LocalDateTime.class));
            verify(hearingResponseRepository, times(0)).saveAll(anyList());
            verify(hearingStatusAuditService, times(0)).saveAuditTriageDetailsWithUpdatedDateOrCurrentDate(any());
        }

        @Test
        void shouldFailWithNoResponseVersion() throws JsonProcessingException {
            JsonNode jsonNode = new ObjectMapper().readTree("{\"query\": {\"match\": \"blah blah\"}}");
            PartiesNotified partiesNotified = generatePartiesNotified(jsonNode);
            when(hearingRepository.existsById(anyLong())).thenReturn(true);
            when(hearingResponseRepository.getHearingResponse(anyLong(), anyInt(), any(LocalDateTime.class)))
                .thenReturn(Collections.emptyList());

            LocalDateTime dateTime = LocalDateTime.now();
            Exception exception = assertThrows(PartiesNotifiedNotFoundException.class, () ->
                partiesNotifiedService
                    .putPartiesNotified(PUT_HEARING_ID, 1, dateTime, partiesNotified, CLIENT_S2S_TOKEN));

            assertEquals(PARTIES_NOTIFIED_NO_SUCH_RESPONSE, exception.getMessage());

            verify(hearingRepository).existsById(PUT_HEARING_ID);
            verify(hearingResponseRepository).getHearingResponse(anyLong(), anyInt(), any(LocalDateTime.class));
            verify(hearingResponseRepository, times(0)).saveAll(anyList());
            verify(hearingStatusAuditService, times(0)).saveAuditTriageDetailsWithUpdatedDateOrCurrentDate(any());
        }

        @Test
        void shouldFailWithNoSuchId() throws JsonProcessingException {
            JsonNode jsonNode = new ObjectMapper().readTree("{\"query\": {\"match\": \"blah blah\"}}");
            PartiesNotified partiesNotified = generatePartiesNotified(jsonNode);
            when(hearingRepository.existsById(PUT_HEARING_ID)).thenReturn(false);

            LocalDateTime dateTime = LocalDateTime.now();
            Exception exception = assertThrows(HearingNotFoundException.class, () ->
                partiesNotifiedService
                    .putPartiesNotified(PUT_HEARING_ID, 1, dateTime, partiesNotified, CLIENT_S2S_TOKEN));

            assertEquals("001 No such id: 2000000000", exception.getMessage());

            verify(hearingRepository).existsById(PUT_HEARING_ID);
            verify(hearingResponseRepository, times(0))
                .getHearingResponse(anyLong(), anyInt(), any(LocalDateTime.class));
            verify(hearingResponseRepository, times(0)).saveAll(anyList());
            verify(hearingStatusAuditService, times(0)).saveAuditTriageDetailsWithUpdatedDateOrCurrentDate(any());
        }

        @DisplayName("shouldFailWithAlreadySet")
        @ParameterizedTest(name = "{displayName} {index}: {0}")
        @MethodSource("hearingResponsesAlreadySet")
        void shouldFailWithAlreadySet(List<HearingResponseEntity> hearingResponses) throws JsonProcessingException {
            JsonNode jsonNode = new ObjectMapper().readTree("{\"query\": {\"match\": \"blah blah\"}}");
            PartiesNotified partiesNotified = generatePartiesNotified(jsonNode);
            when(hearingRepository.existsById(anyLong())).thenReturn(true);

            LocalDateTime dateTime = LocalDateTime.now();
            when(hearingResponseRepository.getHearingResponse(anyLong(), anyInt(), any())).thenReturn(hearingResponses);

            Exception exception = assertThrows(PartiesNotifiedBadRequestException.class, () ->
                partiesNotifiedService
                    .putPartiesNotified(PUT_HEARING_ID, 1, dateTime, partiesNotified, CLIENT_S2S_TOKEN));

            assertEquals("003 Already set", exception.getMessage());

            verify(hearingRepository).existsById(anyLong());
            verify(hearingResponseRepository).getHearingResponse(anyLong(), anyInt(), any(LocalDateTime.class));
            verify(hearingResponseRepository, times(0)).saveAll(anyList());
            verify(hearingStatusAuditService, times(0)).saveAuditTriageDetailsWithUpdatedDateOrCurrentDate(any());
        }

        private static Stream<Arguments> hearingResponsesAlreadySet() {
            LocalDateTime dateTime = LocalDateTime.now();
            return Stream.of(
                arguments(named("One hearing response",
                                List.of(generateHearingResponseEntity(dateTime, dateTime)))
                ),
                arguments(named("Two hearing responses, second already set",
                                List.of(generateHearingResponseEntity(dateTime, null),
                                        generateHearingResponseEntity(dateTime, dateTime)))
                )
            );
        }

        private static HearingResponseEntity generateHearingResponseEntity(LocalDateTime receivedDateTime,
                                                                           LocalDateTime partiesNotifiedDateTime) {
            HearingResponseEntity hearingResponseEntity = new HearingResponseEntity();
            hearingResponseEntity.setRequestVersion(1);
            hearingResponseEntity.setRequestTimeStamp(receivedDateTime);
            hearingResponseEntity.setPartiesNotifiedDateTime(partiesNotifiedDateTime);
            hearingResponseEntity.setHearingResponseId(PUT_HEARING_ID);
            hearingResponseEntity.setHearing(TestingUtil.hearingEntity());
            return hearingResponseEntity;
        }

        private void assertHearingStatusAuditContext(HearingStatusAuditContext hearingStatusAuditContext,
                                                     String expectedEvent,
                                                     JsonNode expectedOtherInfo) {
            assertEquals(expectedEvent,
                         hearingStatusAuditContext.getHearingEvent(),
                         "Hearing status audit context has unexpected hearing event");
            assertEquals(CLIENT_S2S_TOKEN,
                         hearingStatusAuditContext.getSource(),
                         "Hearing status audit context has unexpected source");
            assertEquals(HMC,
                         hearingStatusAuditContext.getTarget(),
                         "Hearing status audit context has unexpected target");
            assertFalse(hearingStatusAuditContext.isUseCurrentTimestamp(),
                        "Hearing status audit context use current timestamp should be false");

            if (expectedOtherInfo == null) {
                assertNull(hearingStatusAuditContext.getOtherInfo(),
                           "Hearing status audit context other info should be null");
            } else {
                assertEquals(expectedOtherInfo,
                             hearingStatusAuditContext.getOtherInfo(),
                             "Hearing status audit context has unexpected other info");
            }
        }

        private void assertHearingResponse(HearingResponseEntity hearingResponse, JsonNode expectedServiceData) {
            assertEquals(expectedServiceData,
                         hearingResponse.getServiceData(),
                         "Hearing response has unexpected service data");
            assertNotNull(hearingResponse.getPartiesNotifiedDateTime(),
                          "Hearing response parties notified date time should not be null");
        }
    }

    @Nested
    @DisplayName("GetPartiesNotified")
    class GetPartiesNotified {
        @Test
        void shouldFindPartiesNotifiedForValidHearingId() {
            final Long hearingId = 2000000001L;
            List<HearingResponseEntity> partiesNotifiedAnswer = generateEntitiesForPartiesNotified(hearingId);

            when(hearingRepository.existsById(hearingId)).thenReturn(true);
            when(hearingResponseRepository.getPartiesNotified(any())).thenReturn(partiesNotifiedAnswer);

            PartiesNotifiedResponses partiesNotifiedResponses =
                partiesNotifiedService.getPartiesNotified(hearingId);
            List<PartiesNotifiedResponse> responses = partiesNotifiedResponses.getResponses();
            assertFalse(responses.isEmpty());
            assertThat(responses).hasSize(3);
            assertThat(responses.get(0).getRequestVersion()).isEqualTo(2);
            assertThat(responses.get(1).getRequestVersion()).isEqualTo(1);
            assertThat(responses.get(2).getRequestVersion()).isEqualTo(1);
            LocalDateTime now = LocalDateTime.now();
            assertThat(responses.get(0).getResponseReceivedDateTime().toLocalDate())
                .isEqualTo(now.minusDays(2).toLocalDate());
            assertThat(responses.get(1).getResponseReceivedDateTime().toLocalDate())
                .isEqualTo(now.minusDays(1).toLocalDate());
            assertThat(responses.get(2).getResponseReceivedDateTime().toLocalDate())
                .isEqualTo(now.minusDays(3).toLocalDate());
        }

        @Test
        void shouldNotFindPartiesNotifiedForValidHearingId() {
            final Long hearingId = 2000000001L;
            List<HearingResponseEntity> partiesNotifiedDateTimesAnswer = new ArrayList<>();
            when(hearingRepository.existsById(hearingId)).thenReturn(true);
            when(hearingResponseRepository.getPartiesNotified(hearingId)).thenReturn(partiesNotifiedDateTimesAnswer);
            PartiesNotifiedResponses partiesNotifiedDateTimes = partiesNotifiedService.getPartiesNotified(hearingId);
            assertTrue(partiesNotifiedDateTimes.getResponses().isEmpty());
        }

        @ParameterizedTest
        @ValueSource(longs = {1000000001L})
        @NullSource
        void shouldFindErrorForInvalidHearingId(Long hearingId) {
            Exception exception = assertThrows(BadRequestException.class, () ->
                partiesNotifiedService.getPartiesNotified(hearingId)
            );
            assertEquals("Invalid hearing Id", exception.getMessage());
        }

        @Test
        void shouldFindErrorForHearingIdNotFound() {
            final Long hearingId = 2000000001L;
            when(hearingRepository.existsById(hearingId)).thenReturn(false);
            Exception exception = assertThrows(HearingNotFoundException.class, () ->
                partiesNotifiedService.getPartiesNotified(hearingId)
            );
            assertEquals("001 No such id: " + hearingId, exception.getMessage());
        }
    }

    private PartiesNotified generatePartiesNotified(JsonNode serviceData) {
        PartiesNotified partiesNotified = new PartiesNotified();
        partiesNotified.setServiceData(serviceData);
        return partiesNotified;
    }
}
