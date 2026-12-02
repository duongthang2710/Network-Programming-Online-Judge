package vn.edu.ptit.npoj.web.system;

public record SystemInfoResponse(
        String name,
        String version,
        String status,
        String publicHost,
        String ptitWsdlHost
) {
}

