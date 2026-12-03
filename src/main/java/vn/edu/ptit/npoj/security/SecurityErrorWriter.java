package vn.edu.ptit.npoj.security;

import java.io.IOException;
import java.time.Clock;
import java.util.Map;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;
import vn.edu.ptit.npoj.web.error.ApiErrorResponse;
import vn.edu.ptit.npoj.observability.RequestCorrelationFilter;

@Component
public class SecurityErrorWriter {

    private final JsonMapper jsonMapper;
    private final Clock clock;

    public SecurityErrorWriter(JsonMapper jsonMapper, Clock clock) {
        this.jsonMapper = jsonMapper;
        this.clock = clock;
    }

    public void write(
            HttpServletResponse response,
            int status,
            String code,
            String message,
            String path
    ) throws IOException {
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        response.setHeader("Cache-Control", "no-store, private");
        response.setHeader("Pragma", "no-cache");
        jsonMapper.writeValue(response.getOutputStream(), new ApiErrorResponse(
                clock.instant(), status, code, message,
                RequestCorrelationFilter.currentRequestId(), path, Map.of()
        ));
    }
}
