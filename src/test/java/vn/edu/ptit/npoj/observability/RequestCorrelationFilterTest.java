package vn.edu.ptit.npoj.observability;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class RequestCorrelationFilterTest {
    private final RequestCorrelationFilter filter = new RequestCorrelationFilter();

    @Test
    void preservesSafeCallerIdAndReturnsItInResponse() throws Exception {
        var request = new MockHttpServletRequest("GET", "/api/v1/system/info");
        request.addHeader(RequestCorrelationFilter.HEADER, "client-request-123");
        var response = new MockHttpServletResponse();

        filter.doFilter(request, response, new MockFilterChain());

        assertThat(response.getHeader(RequestCorrelationFilter.HEADER))
                .isEqualTo("client-request-123");
        assertThat(request.getAttribute(RequestCorrelationFilter.ATTRIBUTE))
                .isEqualTo("client-request-123");
    }

    @Test
    void replacesUnsafeCallerId() throws Exception {
        var request = new MockHttpServletRequest("GET", "/api/v1/system/info");
        request.addHeader(RequestCorrelationFilter.HEADER, "bad id with spaces");
        var response = new MockHttpServletResponse();

        filter.doFilter(request, response, new MockFilterChain());

        assertThat(response.getHeader(RequestCorrelationFilter.HEADER))
                .matches("[0-9a-f]{24}");
    }
}
