package uk.gov.hmcts.reform.hmc.model.listassist;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class LinkedHearingGroup {

    @JsonProperty("linkedHearingGroup")
    private HearingGroup hearingGroup;
}
