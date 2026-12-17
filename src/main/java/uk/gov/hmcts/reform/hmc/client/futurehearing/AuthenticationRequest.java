package uk.gov.hmcts.reform.hmc.client.futurehearing;

public record AuthenticationRequest(String grantType, String clientId, String scope, String clientSecret) {

    public String getRequest() {
        return "grant_type=" + grantType + "&client_id=" + clientId + "&scope=" + scope + "&client_secret="
            + clientSecret;
    }

}
