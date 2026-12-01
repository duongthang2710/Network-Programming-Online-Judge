package vn.edu.ptit.npoj.application.judge;

import java.nio.file.Files;
import java.util.Collection;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import vn.edu.ptit.npoj.config.QuestionCoverageProperties;
import vn.edu.ptit.npoj.domain.judge.QuestionHandler;

@Component
public class QuestionHandlerRuntime {
    private static final Logger log = LoggerFactory.getLogger(QuestionHandlerRuntime.class);

    private final QuestionCoverageProperties properties;
    private final QuestionCoverageManifestReader reader;
    private final QuestionImplementationCatalog catalog;

    public QuestionHandlerRuntime(
            QuestionCoverageProperties properties,
            QuestionCoverageManifestReader reader,
            QuestionImplementationCatalog catalog
    ) {
        this.properties = properties;
        this.reader = reader;
        this.catalog = catalog;
    }

    public List<QuestionHandler> load(Collection<QuestionHandler> staticHandlers) {
        if (!properties.loadOnStartup()) return List.copyOf(staticHandlers);
        if (properties.path() == null || !Files.isRegularFile(properties.path())) {
            if (properties.required()) {
                throw new IllegalStateException("Required question coverage manifest is missing: " + properties.path());
            }
            log.info("Question coverage manifest is not mounted; using {} static handlers", staticHandlers.size());
            return List.copyOf(staticHandlers);
        }
        var manifest = reader.read(properties.path());
        var handlers = catalog.merge(staticHandlers, manifest);
        log.info("Question coverage manifest loaded entries={} runtimeHandlers={}",
                manifest.questions().size(), handlers.size());
        return handlers;
    }
}
