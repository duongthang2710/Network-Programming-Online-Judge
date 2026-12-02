package vn.edu.ptit.npoj.domain.question;

import java.util.Optional;

public interface QuestionCatalogRepository {

    QuestionPage search(
            String keyword,
            String protocolFamily,
            ProtocolType protocolType,
            String level,
            int page,
            int size
    );

    Optional<QuestionDetail> findPublicByAlias(String alias);
}
