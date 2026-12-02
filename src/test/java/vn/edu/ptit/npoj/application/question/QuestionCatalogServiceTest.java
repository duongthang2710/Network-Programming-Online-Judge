package vn.edu.ptit.npoj.application.question;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.Test;
import vn.edu.ptit.npoj.domain.question.ProtocolType;
import vn.edu.ptit.npoj.domain.question.QuestionCatalogRepository;
import vn.edu.ptit.npoj.web.error.ApiException;

class QuestionCatalogServiceTest {

    @Test
    void normalizesCatalogFilters() {
        var repository = mock(QuestionCatalogRepository.class);
        var service = new QuestionCatalogService(repository);

        service.search("  Stream ", " tcp ", "tcp_data", "easy", 1, 25);

        verify(repository).search("stream", "TCP", ProtocolType.TCP_DATA, "EASY", 1, 25);
    }

    @Test
    void rejectsUnknownProtocol() {
        var service = new QuestionCatalogService(mock(QuestionCatalogRepository.class));

        assertThatThrownBy(() -> service.search(null, null, "not-a-protocol", null, 0, 20))
                .isInstanceOf(ApiException.class)
                .hasMessage("Unknown protocol type");
    }

    @Test
    void rejectsProtocolOutsideSelectedFamily() {
        var service = new QuestionCatalogService(mock(QuestionCatalogRepository.class));

        assertThatThrownBy(() -> service.search(null, "UDP", "TCP_DATA", null, 0, 20))
                .isInstanceOf(ApiException.class)
                .hasMessage("Protocol type does not belong to protocol family");
    }
}
