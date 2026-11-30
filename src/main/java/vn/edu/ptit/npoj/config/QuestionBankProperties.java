package vn.edu.ptit.npoj.config;

import java.nio.file.Path;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("app.question-bank")
public record QuestionBankProperties(
        Path path,
        boolean required,
        boolean importOnStartup
) {
}

