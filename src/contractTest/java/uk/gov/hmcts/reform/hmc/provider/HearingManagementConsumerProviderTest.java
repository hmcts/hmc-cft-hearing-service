package uk.gov.hmcts.reform.hmc.provider;

import au.com.dius.pact.provider.junit5.PactVerificationContext;
import au.com.dius.pact.provider.junit5.PactVerificationInvocationContextProvider;
import au.com.dius.pact.provider.junitsupport.IgnoreNoPactsToVerify;
import au.com.dius.pact.provider.junitsupport.Provider;
import au.com.dius.pact.provider.junitsupport.State;
import au.com.dius.pact.provider.junitsupport.loader.PactBroker;
import au.com.dius.pact.provider.junitsupport.loader.VersionSelector;
import au.com.dius.pact.provider.spring.junit5.MockMvcTestTarget;
import com.fasterxml.jackson.databind.SerializationFeature;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.TestTemplate;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.MethodValidationInterceptor;
import uk.gov.hmcts.reform.hmc.ApplicationParams;
import uk.gov.hmcts.reform.hmc.BasePactTesting;
import uk.gov.hmcts.reform.hmc.controllers.HearingManagementController;
import uk.gov.hmcts.reform.hmc.data.SecurityUtils;
import uk.gov.hmcts.reform.hmc.exceptions.RestExceptionHandler;
import uk.gov.hmcts.reform.hmc.model.HearingResponse;
import uk.gov.hmcts.reform.hmc.service.AccessControlService;
import uk.gov.hmcts.reform.hmc.service.HearingManagementService;
import uk.gov.hmcts.reform.hmc.utility.HearingResponsePactUtil;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static uk.gov.hmcts.reform.hmc.constants.Constants.CANCELLATION_REQUESTED;
import static uk.gov.hmcts.reform.hmc.service.AccessControlServiceImpl.HEARING_VIEWER;

@Provider(BasePactTesting.PROVIDER_NAME)
@PactBroker(url = "${PACT_BROKER_URL:http://localhost:80}",
    consumerVersionSelectors = {@VersionSelector(tag = "master", consumer = BasePactTesting.CONSUMER_NAME)})
@IgnoreNoPactsToVerify
class HearingManagementConsumerProviderTest extends BasePactTesting {

    private static final long HEARING_ID = 2000000001L;
    private final HearingManagementService hearingManagementService = mock(HearingManagementService.class);
    private final AccessControlService accessControlService = mock(AccessControlService.class);

    @BeforeEach
    void setUp(PactVerificationContext context) {
        if (context == null) {
            return;
        }
        var controller = new HearingManagementController(
            hearingManagementService, accessControlService, mock(ApplicationParams.class), mock(SecurityUtils.class)
        );
        var controllerProxy = new ProxyFactory(controller);
        controllerProxy.setProxyTargetClass(true);
        controllerProxy.addAdvice(new MethodValidationInterceptor());

        var objectMapper = Jackson2ObjectMapperBuilder.json()
            .featuresToDisable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
            .build();
        var mockMvc = MockMvcBuilders.standaloneSetup(controllerProxy.getProxy())
            .setControllerAdvice(new RestExceptionHandler())
            .setMessageConverters(new MappingJackson2HttpMessageConverter(objectMapper))
            .build();
        var target = new MockMvcTestTarget();
        target.setMockMvc(mockMvc);
        context.setTarget(target);
    }

    @TestTemplate
    @ExtendWith(PactVerificationInvocationContextProvider.class)
    void verifyPactInteractions(PactVerificationContext context) {
        if (context != null) {
            context.verifyInteraction();
        }
    }

    @State("hmc cftHearingService successfully returns case hearings")
    void caseHearingsExist() {
        when(accessControlService.verifyCaseAccess(eq(VALID_CASE_REF), anyList(), any()))
            .thenReturn(List.of(HEARING_VIEWER));
        when(hearingManagementService.getHearings(VALID_CASE_REF, null))
            .thenReturn(HearingResponsePactUtil.generateGetHearingsResponse(VALID_CASE_REF));
        when(hearingManagementService.getHearings(VALID_CASE_REF, VALID_CASE_STATUS))
            .thenReturn(HearingResponsePactUtil.generateGetHearingsResponse(VALID_CASE_REF, VALID_CASE_STATUS));
    }

    @State({
        "hmc cftHearingService throws validation error while trying to return case hearings",
        PROVIDER_NAME + " throws validation error while trying to delete hearing"
    })
    void invalidRequest() {
        // Both requests are rejected by controller validation before calling the service.
    }

    @State(PROVIDER_NAME + " successfully deletes hearing")
    void hearingCanBeDeleted() {
        var response = new HearingResponse();
        response.setHearingRequestId(HEARING_ID);
        response.setStatus(CANCELLATION_REQUESTED);
        response.setTimeStamp(LocalDateTime.of(2024, 10, 1, 10, 0));
        response.setVersionNumber(1);
        when(hearingManagementService.deleteHearingRequest(eq(HEARING_ID), any(), any())).thenReturn(response);
    }
}
