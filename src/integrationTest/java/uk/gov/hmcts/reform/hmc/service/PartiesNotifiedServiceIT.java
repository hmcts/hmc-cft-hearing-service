package uk.gov.hmcts.reform.hmc.service;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.jdbc.Sql;
import uk.gov.hmcts.reform.hmc.BaseTest;
import uk.gov.hmcts.reform.hmc.data.HearingResponseEntity;
import uk.gov.hmcts.reform.hmc.data.HearingStatusAuditEntity;
import uk.gov.hmcts.reform.hmc.exceptions.BadRequestException;
import uk.gov.hmcts.reform.hmc.exceptions.HearingNotFoundException;
import uk.gov.hmcts.reform.hmc.exceptions.PartiesNotifiedBadRequestException;
import uk.gov.hmcts.reform.hmc.exceptions.PartiesNotifiedNotFoundException;
import uk.gov.hmcts.reform.hmc.model.partiesnotified.PartiesNotified;
import uk.gov.hmcts.reform.hmc.model.partiesnotified.PartiesNotifiedResponse;
import uk.gov.hmcts.reform.hmc.model.partiesnotified.PartiesNotifiedResponses;

import java.time.LocalDateTime;
import java.time.Month;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.params.provider.Arguments.arguments;

class PartiesNotifiedServiceIT extends BaseTest {

    private static final String CLIENT_S2S_TOKEN = "TEST_S2S_TOKEN";

    private static final String DELETE_HEARING_DATA_SCRIPT = "classpath:sql/delete-hearing-tables.sql";
    private static final String INSERT_HEARINGS_PARTIES_NOTIFIED = "classpath:sql/insert-hearings-parties-notified.sql";

    private static final Long HEARING_ID_ONE = 2000000001L;
    private static final Long HEARING_ID_TWO = 2000000002L;
    private static final Long HEARING_ID_THREE = 2000000003L;
    private static final Long HEARING_ID_FOUR = 2000000004L;
    private static final Long HEARING_ID_FIVE = 2000000005L;
    private static final Long HEARING_ID_SIX = 2000000006L;
    private static final Long HEARING_ID_SEVEN = 2000000007L;
    private static final Long HEARING_ID_EIGHT = 2000000008L;

    private static final String EVENT_PUT_PARTIES_NOTIFIED = "put-parties-notified";
    private static final String EVENT_PUT_PARTIES_NOTIFIED_MULTIPLE_RESPONSES =
        "put-parties-notified-multiple-responses";
    private static final String TARGET_HMC = "hmc";

    private final PartiesNotifiedService partiesNotifiedService;

    private final EntityManager entityManager;

    @Autowired
    public PartiesNotifiedServiceIT(PartiesNotifiedService partiesNotifiedService,
                                    EntityManager entityManager) {
        this.partiesNotifiedService = partiesNotifiedService;
        this.entityManager = entityManager;
    }

    @Nested
    class PutPartiesNotified {

        @ParameterizedTest
        @ValueSource(longs = {1000000000L, 200000000L})
        @NullSource
        void shouldThrowBadRequestExceptionForInvalidHearingId(Long hearingId) {
            LocalDateTime receivedDateTime = LocalDateTime.of(2026, Month.AUGUST, 1, 12, 0, 0);

            BadRequestException exception =
                assertThrows(BadRequestException.class,
                             () -> partiesNotifiedService.putPartiesNotified(hearingId,
                                                                             1,
                                                                             receivedDateTime,
                                                                             null,
                                                                             CLIENT_S2S_TOKEN),
                             "BadRequestException should be thrown");

            assertExceptionMessage(exception, "Invalid hearing Id");
        }

        @Test
        @Sql(scripts = {DELETE_HEARING_DATA_SCRIPT})
        void shouldThrowHearingNotFoundException() {
            LocalDateTime receivedDateTime = LocalDateTime.of(2026, Month.AUGUST, 1, 12, 0, 0);

            HearingNotFoundException exception =
                assertThrows(HearingNotFoundException.class,
                             () -> partiesNotifiedService.putPartiesNotified(2000000000L,
                                                                             1,
                                                                             receivedDateTime,
                                                                             null,
                                                                             CLIENT_S2S_TOKEN),
                             "HearingNotFoundException should be thrown");

            assertExceptionMessage(exception, "001 No such id: 2000000000");
        }

        @ParameterizedTest
        @MethodSource("noSuchResponse")
        @Sql(scripts = {DELETE_HEARING_DATA_SCRIPT, INSERT_HEARINGS_PARTIES_NOTIFIED})
        void shouldThrowPartiesNotifiedNotFoundException(Long hearingId,
                                                         Integer requestVersion,
                                                         LocalDateTime receivedDateTime) {
            PartiesNotifiedNotFoundException exception =
                assertThrows(PartiesNotifiedNotFoundException.class,
                             () -> partiesNotifiedService.putPartiesNotified(hearingId,
                                                                             requestVersion,
                                                                             receivedDateTime,
                                                                             null,
                                                                             CLIENT_S2S_TOKEN),
                             "PartiesNotifiedNotFoundException should be thrown");

            assertExceptionMessage(exception, "001 No such response");
        }

        @ParameterizedTest
        @MethodSource("partiesAlreadyNotified")
        @Sql(scripts = {DELETE_HEARING_DATA_SCRIPT, INSERT_HEARINGS_PARTIES_NOTIFIED})
        void shouldThrowPartiesNotifiedBadRequestException(int requestVersion, LocalDateTime receivedDateTime) {
            PartiesNotifiedBadRequestException exception =
                assertThrows(PartiesNotifiedBadRequestException.class,
                             () -> partiesNotifiedService.putPartiesNotified(HEARING_ID_THREE,
                                                                             requestVersion,
                                                                             receivedDateTime,
                                                                             null,
                                                                             CLIENT_S2S_TOKEN),
                             "PartiesNotifiedBadRequestException should be thrown");

            assertExceptionMessage(exception, "003 Already set");
        }

        @Test
        @Sql(scripts = {DELETE_HEARING_DATA_SCRIPT, INSERT_HEARINGS_PARTIES_NOTIFIED})
        void shouldUpdateSingleHearingResponse() {
            LocalDateTime receivedDateTime = LocalDateTime.of(2026, Month.AUGUST, 1, 12, 40, 0);
            PartiesNotified partiesNotified = new PartiesNotified();

            partiesNotifiedService.putPartiesNotified(HEARING_ID_FOUR,
                                                      2,
                                                      receivedDateTime,
                                                      partiesNotified,
                                                      CLIENT_S2S_TOKEN);

            List<HearingResponseEntity> hearingResponses = getHearingResponses(HEARING_ID_FOUR);
            assertEquals(3, hearingResponses.size(), "Unexpected number of hearing responses returned");

            LocalDateTime receivedDateTimeNotNotified = LocalDateTime.of(2026, Month.AUGUST, 1, 12, 30, 0);
            assertHearingResponsePartiesNotNotified(hearingResponses.getFirst(), receivedDateTimeNotNotified);
            assertHearingResponsePartiesNotNotified(hearingResponses.get(1), receivedDateTimeNotNotified);

            assertHearingResponsePartiesNotified(hearingResponses.get(2), receivedDateTime);

            List<HearingStatusAuditEntity> hearingStatusAuditEntities = getHearingStatusAudit(HEARING_ID_FOUR);
            assertEquals(1, hearingStatusAuditEntities.size());

            LocalDateTime expectedStatusUpdateDateTime = LocalDateTime.of(2026, Month.AUGUST, 1, 12, 5, 0);
            assertHearingStatusAudit(hearingStatusAuditEntities.getFirst(),
                                     EVENT_PUT_PARTIES_NOTIFIED,
                                     expectedStatusUpdateDateTime,
                                     null);
        }

        @Test
        @Sql(scripts = {DELETE_HEARING_DATA_SCRIPT, INSERT_HEARINGS_PARTIES_NOTIFIED})
        void shouldUpdateMultipleHearingResponses() {
            LocalDateTime receivedDateTime = LocalDateTime.of(2026, Month.AUGUST, 1, 13, 40, 0);
            PartiesNotified partiesNotified = new PartiesNotified();

            partiesNotifiedService.putPartiesNotified(HEARING_ID_FIVE,
                                                      2,
                                                      receivedDateTime,
                                                      partiesNotified,
                                                      CLIENT_S2S_TOKEN);

            List<HearingResponseEntity> hearingResponses = getHearingResponses(HEARING_ID_FIVE);
            assertEquals(3, hearingResponses.size(), "Unexpected number of hearing responses returned");

            LocalDateTime receivedDateTimeNotNotified = LocalDateTime.of(2026, Month.AUGUST, 1, 13, 30, 0);
            assertHearingResponsePartiesNotNotified(hearingResponses.getFirst(), receivedDateTimeNotNotified);

            assertHearingResponsePartiesNotified(hearingResponses.get(1), receivedDateTime);
            assertHearingResponsePartiesNotified(hearingResponses.get(2), receivedDateTime);

            List<HearingStatusAuditEntity> hearingStatusAuditEntities = getHearingStatusAudit(HEARING_ID_FIVE);
            assertEquals(2, hearingStatusAuditEntities.size());

            LocalDateTime expectedStatusUpdateDateTime = LocalDateTime.of(2026, Month.AUGUST, 1, 13, 5, 0);
            String expectedOtherInfo = """
                {"requestVersion":%s,"receivedDateTime":"%s"}""".formatted(2, receivedDateTime);
            assertHearingStatusAudit(hearingStatusAuditEntities.getFirst(),
                                     EVENT_PUT_PARTIES_NOTIFIED_MULTIPLE_RESPONSES,
                                     expectedStatusUpdateDateTime,
                                     expectedOtherInfo);
            assertHearingStatusAudit(hearingStatusAuditEntities.get(1),
                                     EVENT_PUT_PARTIES_NOTIFIED,
                                     expectedStatusUpdateDateTime,
                                     null);
        }

        private static Stream<Arguments> noSuchResponse() {
            return Stream.of(
                arguments(HEARING_ID_ONE, 1, LocalDateTime.of(2026, Month.AUGUST, 1, 9, 0, 0)),
                arguments(HEARING_ID_TWO, 1, LocalDateTime.of(2026, Month.AUGUST, 1, 10, 20, 0)),
                arguments(HEARING_ID_TWO, 2, LocalDateTime.of(2026, Month.AUGUST, 3, 10, 40, 0))
            );
        }

        private static Stream<Arguments> partiesAlreadyNotified() {
            return Stream.of(
                arguments(1, LocalDateTime.of(2026, Month.AUGUST, 1, 11, 30, 0)),
                arguments(2, LocalDateTime.of(2026, Month.AUGUST, 1, 11, 40, 0))
            );
        }

        private List<HearingResponseEntity> getHearingResponses(Long hearingId) {
            String hearingResponseQuery = """
                SELECT   hr
                FROM     HearingResponseEntity hr
                WHERE    hr.hearing.id = %s
                ORDER BY hr.id""".formatted(hearingId);
            return entityManager.createQuery(hearingResponseQuery, HearingResponseEntity.class).getResultList();
        }

        private List<HearingStatusAuditEntity> getHearingStatusAudit(Long hearingId) {
            String hearingStatusAuditQuery = """
                SELECT   hsa
                FROM     HearingStatusAuditEntity hsa
                WHERE    hsa.hearingId = '%s'
                ORDER BY hsa.id""".formatted(hearingId);
            return entityManager.createQuery(hearingStatusAuditQuery, HearingStatusAuditEntity.class).getResultList();
        }

        private void assertHearingResponse(HearingResponseEntity hearingResponse,
                                           Integer expectedRequestVersion,
                                           LocalDateTime expectedReceivedDateTime) {
            String messagePrefix = "Hearing response " + hearingResponse.getHearingResponseId() + " has unexpected";

            assertEquals(expectedRequestVersion,
                         hearingResponse.getRequestVersion(),
                         messagePrefix + "request version");
            assertEquals(expectedReceivedDateTime,
                         hearingResponse.getRequestTimeStamp(),
                         messagePrefix + "received date time");
        }

        private void assertHearingResponsePartiesNotified(HearingResponseEntity hearingResponse,
                                                          LocalDateTime expectedReceivedDateTime) {
            assertHearingResponse(hearingResponse, 2, expectedReceivedDateTime);
            assertNotNull(hearingResponse.getPartiesNotifiedDateTime(),
                          "Hearing response " + hearingResponse.getHearingResponseId()
                              + " parties notified date time should not be null");
        }

        private void assertHearingResponsePartiesNotNotified(HearingResponseEntity hearingResponse,
                                                             LocalDateTime expectedReceivedDateTime) {
            assertHearingResponse(hearingResponse, 1, expectedReceivedDateTime);
            assertNull(hearingResponse.getPartiesNotifiedDateTime(),
                       "Hearing response " + hearingResponse.getHearingResponseId()
                           + " parties notified date time should be null");
        }

        private void assertHearingStatusAudit(HearingStatusAuditEntity hearingStatusAudit,
                                              String expectedEvent,
                                              LocalDateTime expectedStatusUpdateDateTime,
                                              String expectedOtherInfo) {
            String messagePrefix = "Hearing status audit for hearing " + hearingStatusAudit.getHearingId() + " ";
            String messagePrefixUnexpected = messagePrefix + "has unexpected ";

            assertEquals(expectedEvent,
                         hearingStatusAudit.getHearingEvent(),
                         messagePrefixUnexpected + "hearing event");
            assertEquals(CLIENT_S2S_TOKEN, hearingStatusAudit.getSource(), messagePrefixUnexpected + "source");
            assertEquals(TARGET_HMC, hearingStatusAudit.getTarget(), messagePrefixUnexpected + "target");
            assertEquals(expectedStatusUpdateDateTime,
                         hearingStatusAudit.getStatusUpdateDateTime(),
                         messagePrefixUnexpected + "status update date time");

            JsonNode otherInfoNode = hearingStatusAudit.getOtherInfo();
            if (expectedOtherInfo == null) {
                assertNull(otherInfoNode, messagePrefix + "other info should be null");
            } else {
                assertNotNull(otherInfoNode, messagePrefix + "other info should not be null");
                assertEquals(expectedOtherInfo, otherInfoNode.toString(), messagePrefixUnexpected + "other info");
            }
        }
    }

    @Nested
    class GetPartiesNotified {

        private static final String SERVICE_DATA = """
            {"serviceData":"service data"}""";

        @ParameterizedTest
        @ValueSource(longs = {1000000000L, 200000000L})
        @NullSource
        void shouldThrowBadRequestExceptionForInvalidHearingId(Long hearingId) {
            BadRequestException exception =
                assertThrows(BadRequestException.class,
                             () -> partiesNotifiedService.getPartiesNotified(hearingId),
                             "BadRequestException should be thrown");

            assertExceptionMessage(exception, "Invalid hearing Id");
        }

        @Test
        @Sql(scripts = {DELETE_HEARING_DATA_SCRIPT})
        void shouldThrowHearingNotFoundException() {
            HearingNotFoundException exception =
                assertThrows(HearingNotFoundException.class,
                             () -> partiesNotifiedService.getPartiesNotified(2000000000L),
                             "HearingNotFoundException should be thrown");

            assertExceptionMessage(exception, "001 No such id: 2000000000");
        }

        @ParameterizedTest
        @ValueSource(longs = {2000000001, 2000000002})
        @Sql(scripts = {DELETE_HEARING_DATA_SCRIPT, INSERT_HEARINGS_PARTIES_NOTIFIED})
        void shouldReturnEmptyResponsesList(Long hearingId) {
            PartiesNotifiedResponses partiesNotifiedResponses = partiesNotifiedService.getPartiesNotified(hearingId);

            assertPartiesNotifiedResponsesHearingId(partiesNotifiedResponses.getHearingID(), hearingId);

            assertTrue(partiesNotifiedResponses.getResponses().isEmpty(),
                       "Parties notified responses should have empty responses list");
        }

        @Test
        @Sql(scripts = {DELETE_HEARING_DATA_SCRIPT, INSERT_HEARINGS_PARTIES_NOTIFIED})
        void shouldReturnOnlyNotifiedResponses() {
            PartiesNotifiedResponses partiesNotifiedResponses =
                partiesNotifiedService.getPartiesNotified(HEARING_ID_SIX);

            assertPartiesNotifiedResponsesHearingId(partiesNotifiedResponses.getHearingID(), HEARING_ID_SIX);

            List<PartiesNotifiedResponse> responses = partiesNotifiedResponses.getResponses();
            assertPartiesNotifiedResponsesResponsesSize(responses, 1);

            LocalDateTime expectedReceivedDateTime = LocalDateTime.of(2026, Month.AUGUST, 1, 14, 30, 0);
            LocalDateTime expectedPartiesNotifiedDateTime = LocalDateTime.of(2026, Month.AUGUST, 1, 14, 35, 0);
            assertPartiesNotifiedResponse(responses.getFirst(),
                                          expectedReceivedDateTime,
                                          1,
                                          expectedPartiesNotifiedDateTime);
        }

        @Test
        @Sql(scripts = {DELETE_HEARING_DATA_SCRIPT, INSERT_HEARINGS_PARTIES_NOTIFIED})
        void shouldReturnNotifiedResponsesInExpectedOrder() {
            PartiesNotifiedResponses partiesNotifiedResponses =
                partiesNotifiedService.getPartiesNotified(HEARING_ID_SEVEN);

            assertPartiesNotifiedResponsesHearingId(partiesNotifiedResponses.getHearingID(), HEARING_ID_SEVEN);

            List<PartiesNotifiedResponse> responses = partiesNotifiedResponses.getResponses();
            assertPartiesNotifiedResponsesResponsesSize(responses, 2);

            LocalDateTime expectedReceivedDateTimeReqTwo = LocalDateTime.of(2026, Month.AUGUST, 1, 15, 40, 0);
            LocalDateTime expectedPartiesNotifiedDateTimeReqTwo = LocalDateTime.of(2026, Month.AUGUST, 1, 15, 45, 0);
            assertPartiesNotifiedResponse(responses.getFirst(),
                                          expectedReceivedDateTimeReqTwo,
                                          2,
                                          expectedPartiesNotifiedDateTimeReqTwo);

            LocalDateTime expectedReceivedDateTimeReqOne = LocalDateTime.of(2026, Month.AUGUST, 1, 15, 30, 0);
            LocalDateTime expectedPartiesNotifiedDateTimeReqOne = LocalDateTime.of(2026, Month.AUGUST, 1, 15, 35, 0);
            assertPartiesNotifiedResponse(responses.get(1),
                                          expectedReceivedDateTimeReqOne,
                                          1,
                                          expectedPartiesNotifiedDateTimeReqOne);
        }

        @Test
        @Sql(scripts = {DELETE_HEARING_DATA_SCRIPT, INSERT_HEARINGS_PARTIES_NOTIFIED})
        void shouldReturnNonUniqueNotifiedResponses() {
            PartiesNotifiedResponses partiesNotifiedResponses =
                partiesNotifiedService.getPartiesNotified(HEARING_ID_EIGHT);

            assertPartiesNotifiedResponsesHearingId(partiesNotifiedResponses.getHearingID(), HEARING_ID_EIGHT);

            List<PartiesNotifiedResponse> responses = partiesNotifiedResponses.getResponses();
            assertPartiesNotifiedResponsesResponsesSize(responses, 3);

            LocalDateTime expectedReceivedDateTimeReqTwo = LocalDateTime.of(2026, Month.AUGUST, 1, 16, 40, 0);
            LocalDateTime expectedPartiesNotifiedDateTimeReqTwo = LocalDateTime.of(2026, Month.AUGUST, 1, 16, 45, 0);
            assertPartiesNotifiedResponse(responses.getFirst(),
                                          expectedReceivedDateTimeReqTwo,
                                          2,
                                          expectedPartiesNotifiedDateTimeReqTwo);
            assertPartiesNotifiedResponse(responses.get(1),
                                          expectedReceivedDateTimeReqTwo,
                                          2,
                                          expectedPartiesNotifiedDateTimeReqTwo);

            LocalDateTime expectedReceivedDateTimeReqOne = LocalDateTime.of(2026, Month.AUGUST, 1, 16, 30, 0);
            LocalDateTime expectedPartiesNotifiedDateTimeReqOne = LocalDateTime.of(2026, Month.AUGUST, 1, 16, 35, 0);
            assertPartiesNotifiedResponse(responses.get(2),
                                          expectedReceivedDateTimeReqOne,
                                          1,
                                          expectedPartiesNotifiedDateTimeReqOne);
        }

        private void assertPartiesNotifiedResponsesHearingId(String hearingId, Long expectedHearingId) {
            assertEquals(String.valueOf(expectedHearingId),
                         hearingId,
                         "Parties notified responses has unexpected hearing id");
        }

        private void assertPartiesNotifiedResponsesResponsesSize(List<PartiesNotifiedResponse> responses,
                                                                 int expectedSize) {
            assertEquals(expectedSize,
                         responses.size(),
                         "Parties notified responses has unexpected number of responses");
        }

        private void assertPartiesNotifiedResponse(PartiesNotifiedResponse partiesNotifiedResponse,
                                                   LocalDateTime expectedReceivedDateTime,
                                                   Integer expectedRequestVersion,
                                                   LocalDateTime expectedPartiesNotifiedDateTime) {
            assertEquals(expectedReceivedDateTime,
                         partiesNotifiedResponse.getResponseReceivedDateTime(),
                         "Parties notified response has unexpected received date time");
            assertEquals(expectedRequestVersion,
                         partiesNotifiedResponse.getRequestVersion(),
                         "Parties notified response has unexpected request version");
            assertEquals(expectedPartiesNotifiedDateTime,
                         partiesNotifiedResponse.getPartiesNotified(),
                         "Parties notified response has unexpected parties notified date time");

            JsonNode serviceData = partiesNotifiedResponse.getServiceData();
            assertNotNull(serviceData, "Parties notified response service data should not be null");
            assertEquals(SERVICE_DATA,
                         serviceData.toString(),
                         "Parties notified response has unexpected service data");
        }
    }

    private void assertExceptionMessage(Exception exception, String expectedMessage) {
        assertEquals(expectedMessage,
                     exception.getMessage(),
                     exception.getClass().getSimpleName() + " has unexpected message");
    }
}
