package vn.edu.ptit.npoj.application.question;

import java.nio.file.Files;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import vn.edu.ptit.npoj.config.QuestionBankProperties;

@Component
public class QuestionBankStartupImporter implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(QuestionBankStartupImporter.class);

    private final QuestionBankProperties properties;
    private final QuestionImportService importService;

    public QuestionBankStartupImporter(
            QuestionBankProperties properties,
            QuestionImportService importService
    ) {
        this.properties = properties;
        this.importService = importService;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!properties.importOnStartup()) {
            log.info("Question bank startup import is disabled");
            return;
        }
        if (properties.path() == null || !Files.isRegularFile(properties.path())) {
            if (properties.required()) {
                throw new IllegalStateException("Required question bank is missing: " + properties.path());
            }
            log.warn("Question bank not found; startup import skipped path={}", properties.path());
            return;
        }

        var result = importService.importFrom(properties.path());
        log.info(
                "Question bank imported total={} created={} updated={} unchanged={}",
                result.total(), result.created(), result.updated(), result.unchanged()
        );
    }
}
