package vn.edu.ptit.npoj.domain.question;

import java.util.Optional;

public interface QuestionCatalogRepository {

    QuestionPage search(
            String keyword,
            ProtocolType protocolType,
            String level,
            int page,
            int size
    );

    Optional<QuestionDetail> findPublicByAlias(String alias);
}
