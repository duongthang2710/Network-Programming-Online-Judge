package vn.edu.ptit.npoj.application.judge;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;
import vn.edu.ptit.npoj.domain.judge.QuestionHandler;

class ModernQuestionCoverageTest {
    private static final Set<String> EXPECTED_ALIASES = Set.of(
            "Q1511", "Q1512", "Q1521", "Q1522", "Q1531", "Q1532", "Q1541", "Q1542",
            "Q1551", "Q1552", "Q1561", "Q1562", "Q1611", "Q1612", "Q1621", "Q1622",
            "Q1631", "Q1632", "Q1711", "Q1712", "Q1721", "Q1722", "Q1731", "Q1732",
            "Q1741", "Q1742", "Q1811", "Q1812", "Q1821", "Q1822", "Q1831", "Q1832",
            "Q1841", "Q1842", "Q1851", "Q1852", "Q1861", "Q1862", "Q1871", "Q1872",
            "Q1881", "Q1882", "Q1891", "Q1892", "Q1911", "Q1912", "Q1921", "Q1922",
            "Q1931", "Q1932", "Q1941", "Q1942", "Q2011", "Q2012", "Q2021", "Q2022",
            "Q2031", "Q2032", "Q2041", "Q2051", "Q2061", "Q2071", "Q2072", "Q2081",
            "Q2082", "Q2091", "Q2092", "Q2111", "Q2112", "Q2113", "Q2121", "Q2122",
            "Q2123", "Q2131", "Q2132", "Q2133", "Q2141", "Q2142", "Q2143", "Q2144",
            "Q2151", "Q2152", "Q2153", "Q2154", "Q2161", "Q2162", "Q2163", "Q2164",
            "Q2171", "Q2172", "Q2173", "Q2174", "Q2181", "Q2182", "Q2183", "Q2184",
            "Q2191", "Q2192", "Q2193", "Q2194", "Q2211", "Q2212", "Q2213", "Q2221",
            "Q2222", "Q2223", "Q2231", "Q2232", "Q2233", "Q2241", "Q2242", "Q2251",
            "Q2252", "Q2261", "Q2262"
    );

    @Test
    void coversEveryModernAliasExactlyOnce() {
        List<QuestionHandler> handlers = new ArrayList<>(List.of(
                new Q1511Handler(), new Q1512Handler(), new Q1521Handler(), new Q1522Handler(),
                new Q1531Handler(), new Q1532Handler(), new Q1541Handler(), new Q1551Handler(),
                new Q1552Handler(), new Q1561Handler(), new Q1562Handler(), new Q1611Handler(),
                new Q1612Handler(), new Q1621Handler(), new Q1622Handler(), new Q1631Handler(),
                new Q1711Handler(), new Q1712Handler(), new Q2011Handler(), new Q2021Handler(),
                new Q2031Handler(), new Q2041Handler(), new Q2051Handler(), new Q2061Handler(),
                new Q2111Handler(), new Q2121Handler(), new Q2131Handler(), new Q2133Handler(),
                new Q2211Handler()
        ));
        handlers.addAll(new ModernSocketQuestionFamily().handlers());
        handlers.addAll(new ModernRmiQuestionFamily().handlers());
        handlers.addAll(new ModernSoapQuestionFamily().handlers());
        handlers.addAll(new ModernRestFoundationQuestionFamily().handlers());
        handlers.addAll(new ModernRestAdvancedQuestionFamily().handlers());
        handlers.addAll(new ModernGrpcQuestionFamily().handlers());

        assertThat(handlers).hasSize(115);
        assertThat(handlers).extracting(QuestionHandler::alias).doesNotHaveDuplicates();
        assertThat(handlers).extracting(QuestionHandler::alias)
                .containsExactlyInAnyOrderElementsOf(EXPECTED_ALIASES);
    }
}
