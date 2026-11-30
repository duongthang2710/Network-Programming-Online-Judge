package vn.edu.ptit.npoj.web.auth;

import org.springframework.security.web.csrf.CsrfToken;

public record CsrfResponse(String token, String headerName, String parameterName) {
    static CsrfResponse from(CsrfToken token) {
        return new CsrfResponse(token.getToken(), token.getHeaderName(), token.getParameterName());
    }
}
