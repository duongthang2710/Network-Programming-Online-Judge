package vn.edu.ptit.npoj.web.system;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.edu.ptit.npoj.config.ApplicationProperties;

@RestController
@RequestMapping("/api/v1/system")
public class SystemInfoController {

    private final ApplicationProperties applicationProperties;

    public SystemInfoController(ApplicationProperties applicationProperties) {
        this.applicationProperties = applicationProperties;
    }

    @GetMapping("/info")
    public SystemInfoResponse info() {
        return new SystemInfoResponse(
                applicationProperties.name(),
                applicationProperties.version(),
                "UP",
                applicationProperties.publicHost(),
                applicationProperties.ptitWsdlHost()
        );
    }
}

