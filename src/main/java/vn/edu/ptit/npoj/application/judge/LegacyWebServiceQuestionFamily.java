package vn.edu.ptit.npoj.application.judge;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.function.LongFunction;

import org.springframework.stereotype.Component;
import vn.edu.ptit.npoj.domain.judge.AnswerComparators;
import vn.edu.ptit.npoj.domain.judge.GeneratedChallenge;
import vn.edu.ptit.npoj.domain.judge.QuestionHandler;
import vn.edu.ptit.npoj.domain.question.ProtocolType;

/** Legacy SOAP 1.1 profiles historically labelled WS in the question bank. */
@Component
public class LegacyWebServiceQuestionFamily implements QuestionHandlerFamily {
    private static final String ITEMS = "\u001e";
    private static final Map<ProtocolType, List<String>> ALIASES = Map.of(
            ProtocolType.WS_DATA, List.of("JNP-961", "JNP-1411", "JNP-1412", "JNP-1413",
                    "JNP-1414", "JNP-1415", "JNP-1416", "JNP-1417", "JNP-1418", "JNP-1419", "JNP-1420"),
            ProtocolType.WS_CHARACTER, range(1421, 1429)
    );

    @Override public String name() { return "legacy-web-service"; }

    @Override
    public Collection<QuestionHandler> handlers() {
        List<QuestionHandler> handlers = new ArrayList<>();
        ALIASES.forEach((protocol, aliases) -> aliases.forEach(alias -> handlers.add(
                new DeclarativeQuestionHandler(alias, protocol, generator(alias),
                        AnswerComparators.exactText()))));
        return List.copyOf(handlers);
    }

    private static LongFunction<GeneratedChallenge> generator(String alias) {
        return ignored -> switch (alias) {
            case "JNP-961" -> challenge("34,3,30,9,5", "9534330");
            case "JNP-1411" -> challenge("1,2,3,4,5", "15");
            case "JNP-1412" -> challenge("3,5,1,4,2", "[2,4]");
            case "JNP-1413" -> challenge("3,3,3,1,2,2", "1" + ITEMS + "1" + ITEMS
                    + "2" + ITEMS + "2" + ITEMS + "3" + ITEMS + "3");
            case "JNP-1414" -> challenge("1,2,2,3,4,3,5", "[1,2,3,4,5]");
            case "JNP-1415" -> challenge("1,2,3,4,5,6", "[2,1,4,3,6,5]");
            case "JNP-1416" -> challenge("5,10,16", "101" + ITEMS + "1010" + ITEMS + "10000");
            case "JNP-1417" -> challenge("28,45,17", "2, 2, 7" + ITEMS + "3, 3, 5" + ITEMS + "17");
            case "JNP-1418" -> challenge("64,31", "100|40" + ITEMS + "37|1f");
            case "JNP-1419" -> challenge("DOUBLE:0.75", "[3,4]");
            case "JNP-1420" -> challenge("DOUBLE:12.69", "[6,1,2,3,4,6,12]");
            case "JNP-1421" -> challenge("CHAR_ARRAY:100,97,99,98", "[97,98,99,100]");
            case "JNP-1422" -> challenge("CHAR_ARRAY:97,98,99,100", "[100,97,98,99]");
            case "JNP-1423" -> challenge("hello world_example",
                    "HelloWorldExample" + ITEMS + "helloWorldExample" + ITEMS + "hello_world_example");
            case "JNP-1424" -> challenge("Net@work-2026!", "krowteN");
            case "JNP-1425" -> challenge("apple banana fig pineapple", "pineapple;fig");
            case "JNP-1426" -> challenge("STRING_ARRAY:apple" + ITEMS + "banana" + ITEMS + "fig" + ITEMS + "pineapple",
                    "pineapple;fig");
            case "JNP-1427" -> challenge("STRING_ARRAY:apple" + ITEMS + "banana" + ITEMS + "fig" + ITEMS + "pineapple",
                    "fig" + ITEMS + "apple" + ITEMS + "banana" + ITEMS + "pineapple");
            case "JNP-1428" -> challenge("STRING_ARRAY:apple" + ITEMS + "banana" + ITEMS + "pear" + ITEMS + "grape" + ITEMS + "kiwi",
                    "apple,grape,kiwi,pear" + ITEMS + "banana");
            case "JNP-1429" -> challenge("STRING_ARRAY:apple" + ITEMS + "kiwi" + ITEMS + "banana" + ITEMS + "pear",
                    "apple" + ITEMS + "kiwi" + ITEMS + "pear" + ITEMS + "banana");
            default -> throw new IllegalArgumentException("Unsupported legacy WS alias " + alias);
        };
    }

    private static List<String> range(int first, int last) {
        List<String> aliases = new ArrayList<>();
        for (int code = first; code <= last; code++) aliases.add("JNP-" + code);
        return List.copyOf(aliases);
    }

    private static GeneratedChallenge challenge(String payload, String answer) {
        return new GeneratedChallenge(payload, answer);
    }
}
