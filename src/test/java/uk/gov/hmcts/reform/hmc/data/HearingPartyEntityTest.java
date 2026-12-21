package uk.gov.hmcts.reform.hmc.data;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import uk.gov.hmcts.reform.hmc.utils.TestingUtil;

import static org.junit.jupiter.api.Assertions.assertEquals;

class HearingPartyEntityTest {

    @Nested
    class GetClone {
        @Test
        void shouldMatchOnBasicField() {
            HearingPartyEntity hearingPartyEntity = TestingUtil.hearingPartyEntityForClone();
            HearingPartyEntity response = new HearingPartyEntity(hearingPartyEntity);
            assertEquals(2, response.getUnavailabilityEntity().size());
            assertEquals(1, response.getReasonableAdjustmentsEntity().size());
            assertEquals(1, response.getContactDetailsEntity().size());
            assertEquals(2, response.getPartyRelationshipDetailsEntity().size());
            assertEquals("name", response.getOrganisationDetailEntity().getOrganisationName());
            assertEquals("code", response.getOrganisationDetailEntity().getOrganisationTypeCode());
            assertEquals("reference", response.getOrganisationDetailEntity().getHmctsOrganisationReference());
        }
    }

    @Test
    void testCopyForNewRequest() {
        HearingPartyEntity hearingPartyEntity = TestingUtil.hearingPartyEntityInd();
        HearingPartyEntity copy = hearingPartyEntity.copyForNewRequest();
        assertEquals(2, copy.getPartyRelationshipDetailsEntity().size());
        assertEquals("A", copy.getPartyRelationshipDetailsEntity().get(0).getRelationshipType());
        assertEquals("P1", copy.getPartyRelationshipDetailsEntity().get(0)
            .getTargetTechParty().getPartyReference());
        assertEquals("B", copy.getPartyRelationshipDetailsEntity().get(1).getRelationshipType());
        assertEquals("P2", copy.getPartyRelationshipDetailsEntity().get(1)
            .getTargetTechParty().getPartyReference());

    }

    @Test
    void testCopyForReasonableAdjustmentsAndContactDetails()  {
        HearingPartyEntity hearingPartyEntity = TestingUtil.hearingPartyEntityForClone();
        HearingPartyEntity copy = hearingPartyEntity.copyForNewRequest();
        assertEquals(1, copy.getReasonableAdjustmentsEntity().size());
        assertEquals("A", copy.getPartyRelationshipDetailsEntity().get(0).getRelationshipType());
        assertEquals(1, copy.getContactDetailsEntity().size());
        assertEquals("email", copy.getContactDetailsEntity().get(0).getContactType());
        assertEquals("hearing.channel@email.com", copy.getContactDetailsEntity().get(0).getContactDetails());
    }
}
