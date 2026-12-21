package uk.gov.hmcts.reform.hmc.data;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;


@Builder
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RoleAssignmentResponse {

    @JsonProperty("roleAssignmentResponse")
    private List<RoleAssignmentResource> roleAssignmentResources;
}

