package uk.gov.hmcts.reform.hmc.controllers;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.gov.hmcts.reform.hmc.PartiesNotifiedCommonGeneration;
import uk.gov.hmcts.reform.hmc.data.SecurityUtils;
import uk.gov.hmcts.reform.hmc.model.partiesnotified.PartiesNotified;
import uk.gov.hmcts.reform.hmc.model.partiesnotified.PartiesNotifiedResponse;
import uk.gov.hmcts.reform.hmc.model.partiesnotified.PartiesNotifiedResponses;
import uk.gov.hmcts.reform.hmc.service.AccessControlService;
import uk.gov.hmcts.reform.hmc.service.PartiesNotifiedService;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PartiesNotifiedControllerTest extends PartiesNotifiedCommonGeneration {

    private static final String CLIENT_S2S_TOKEN = "xui_webapp";

    @Mock
    private PartiesNotifiedService partiesNotifiedService;

    @Mock
    private AccessControlService accessControlService;

    @Mock
    private SecurityUtils securityUtils;

    @InjectMocks
    private PartiesNotifiedController controller;

    @Nested
    @DisplayName("PutPartiesNotified")
    class PutPartiesNotified {

        @BeforeEach
        void setUp() {
            when(securityUtils.getServiceNameFromS2SToken(any())).thenReturn(CLIENT_S2S_TOKEN);
        }

        @Test
        void shouldReturn200_whenRequestDetailsArePresent() throws JsonProcessingException {
            JsonNode jsonNode = new ObjectMapper().readTree("{\"query\": {\"match\": \"blah blah\"}}");
            PartiesNotified partiesNotified = new PartiesNotified();
            partiesNotified.setServiceData(jsonNode);

            LocalDateTime receivedDateTime = LocalDateTime.now();

            controller.putPartiesNotified(partiesNotified, CLIENT_S2S_TOKEN, 1L, 10, receivedDateTime);

            verify(accessControlService).verifyAccess(eq(1L), anyList());
            verify(securityUtils).getServiceNameFromS2SToken(any());
            verify(partiesNotifiedService)
                .putPartiesNotified(1L, 10, receivedDateTime, partiesNotified, CLIENT_S2S_TOKEN);
        }
    }

    @Nested
    @DisplayName("GetPartiesNotified")
    class GetPartiesNotified {

        @Test
        void shouldReturn200_whenNo_PartiesNotifiedDateTimes() {
            final Long hearingId = 2000000099L;

            PartiesNotifiedResponses responsesExpected = new PartiesNotifiedResponses();
            responsesExpected.setHearingID(String.valueOf(hearingId));
            responsesExpected.setResponses(new ArrayList<>());

            when(partiesNotifiedService.getPartiesNotified(hearingId)).thenReturn(responsesExpected);

            PartiesNotifiedResponses responses = controller.getPartiesNotified(hearingId);

            assertEquals(String.valueOf(hearingId), responses.getHearingID());
            assertTrue(responses.getResponses().isEmpty());

            verify(accessControlService).verifyAccess(eq(hearingId), anyList());
            verify(partiesNotifiedService).getPartiesNotified(hearingId);
        }

        @Test
        void shouldReturn200_whenSome_PartiesNotifiedDateTimes() {
            final Long hearingId = 2000000099L;

            PartiesNotifiedResponses responsesExpected = new PartiesNotifiedResponses();
            responsesExpected.setHearingID(String.valueOf(hearingId));
            List<PartiesNotifiedResponse> partiesNotifiedExpectedList = generateResponses();
            responsesExpected.setResponses(partiesNotifiedExpectedList);

            when(partiesNotifiedService.getPartiesNotified(hearingId)).thenReturn(responsesExpected);

            PartiesNotifiedResponses responses = controller.getPartiesNotified(hearingId);

            assertEquals(String.valueOf(hearingId), responses.getHearingID());
            assertFalse(responses.getResponses().isEmpty());

            verify(accessControlService).verifyAccess(eq(hearingId), anyList());
            verify(partiesNotifiedService).getPartiesNotified(hearingId);
        }
    }
}
