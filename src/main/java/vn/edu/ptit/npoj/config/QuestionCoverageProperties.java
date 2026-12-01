package vn.edu.ptit.npoj.config;

import java.nio.file.Path;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("app.question-coverage")
public record QuestionCoverageProperties(
        Path path,
        boolean required,
        boolean loadOnStartup,
        boolean bootstrapOnStartup
) {
}
