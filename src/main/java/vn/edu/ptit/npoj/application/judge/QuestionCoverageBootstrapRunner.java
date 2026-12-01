package vn.edu.ptit.npoj.application.judge;

import java.nio.file.Files;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import vn.edu.ptit.npoj.application.question.QuestionBankReader;
import vn.edu.ptit.npoj.config.QuestionBankProperties;
import vn.edu.ptit.npoj.config.QuestionCoverageProperties;
import vn.edu.ptit.npoj.domain.judge.QuestionCoverageManifest;

@Component
public class QuestionCoverageBootstrapRunner implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(QuestionCoverageBootstrapRunner.class);

    private final QuestionBankProperties bankProperties;
    private final QuestionCoverageProperties coverageProperties;
    private final QuestionBankReader bankReader;
    private final QuestionCoverageManifestReader manifestReader;
    private final QuestionCoverageManifestWriter manifestWriter;
    private final QuestionCoverageBootstrapper bootstrapper;
    private final QuestionHandlerRegistry handlers;

    public QuestionCoverageBootstrapRunner(
            QuestionBankProperties bankProperties,
            QuestionCoverageProperties coverageProperties,
            QuestionBankReader bankReader,
            QuestionCoverageManifestReader manifestReader,
            QuestionCoverageManifestWriter manifestWriter,
            QuestionCoverageBootstrapper bootstrapper,
            QuestionHandlerRegistry handlers
    ) {
        this.bankProperties = bankProperties;
        this.coverageProperties = coverageProperties;
        this.bankReader = bankReader;
        this.manifestReader = manifestReader;
        this.manifestWriter = manifestWriter;
        this.bootstrapper = bootstrapper;
        this.handlers = handlers;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!coverageProperties.bootstrapOnStartup()) return;
        if (bankProperties.path() == null || !Files.isRegularFile(bankProperties.path())) {
            throw new IllegalStateException("Cannot bootstrap coverage without question bank: " + bankProperties.path());
        }
        if (coverageProperties.path() == null) {
            throw new IllegalStateException("Cannot bootstrap coverage without a target path");
        }
        if (bankProperties.path().toAbsolutePath().normalize()
                .equals(coverageProperties.path().toAbsolutePath().normalize())) {
            throw new IllegalStateException("Coverage target must not overwrite the question bank");
        }
        QuestionCoverageManifest existing = Files.isRegularFile(coverageProperties.path())
                ? manifestReader.read(coverageProperties.path()) : null;
        var sources = bankReader.read(bankProperties.path());
        var manifest = bootstrapper.bootstrap(sources, handlers.all(), existing);
        manifestWriter.write(coverageProperties.path(), manifest);
        long supported = manifest.questions().stream()
                .filter(entry -> entry.status() == vn.edu.ptit.npoj.domain.question.QuestionSupportStatus.SUPPORTED)
                .count();
        log.info("Private question coverage bootstrapped total={} supported={}",
                manifest.questions().size(), supported);
    }
}
