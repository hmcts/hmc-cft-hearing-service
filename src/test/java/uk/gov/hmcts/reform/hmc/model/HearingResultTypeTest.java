package uk.gov.hmcts.reform.hmc.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import static org.junit.jupiter.api.Assertions.assertEquals;

class HearingResultTypeTest {

    @Mock
    private HearingResultType hearingResultType;

    @Test
    @DisplayName("should get result type by label")
    void shouldGetResultTypeByLabel() {
        HearingResultType resultType = hearingResultType.getByLabel("COMPLETED");
        assertEquals(HearingResultType.COMPLETED, resultType);
    }

    @Test
    void shouldVerifyWhenHearingTypeIsNonValid() {
        assertEquals(null, hearingResultType.getByLabel("random"));
    }

}
