package vn.edu.ptit.npoj.application.judge;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.function.LongFunction;

import org.springframework.stereotype.Component;
import vn.edu.ptit.npoj.domain.judge.AnswerComparators;
import vn.edu.ptit.npoj.domain.judge.GeneratedChallenge;
import vn.edu.ptit.npoj.domain.judge.QuestionHandler;
import vn.edu.ptit.npoj.domain.question.ProtocolType;

/** Compatibility profiles for the original RMI primitive/string contracts. */
@Component
public class LegacyRmiQuestionFamily implements QuestionHandlerFamily {
    private static final Map<ProtocolType, List<String>> ALIASES = Map.of(
            ProtocolType.RMI_BYTE, range(1311, 1320),
            ProtocolType.RMI_DATA, range(1321, 1330),
            ProtocolType.RMI_CHARACTER, range(1331, 1340)
    );

    @Override public String name() { return "legacy-rmi"; }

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
            case "JNP-1311" -> bytes("49,50,51,52", xor(new byte[]{49, 50, 51, 52}, "PTIT"));
            case "JNP-1312" -> bytes("65,66,67,88,89,90", rawBytes(71, 72, 73, 94, 95, 96));
            case "JNP-1313" -> bytes("65,65,65,66,66,67", "65,3,66,2,67,1");
            case "JNP-1314" -> bytes(csv("bmV0d29yaw=="), "network");
            case "JNP-1315" -> bytes("10,31,127", "0a1f7f");
            case "JNP-1316" -> bytes("8,64,127", "010100177");
            case "JNP-1317" -> bytes("7,2,9,4,2", "7,0");
            case "JNP-1318" -> bytes("1,2,3,4,5,6", "2,4,6,1,3,5");
            case "JNP-1319" -> bytes("4,2,4,3,2,4", "3,1");
            case "JNP-1320" -> bytes("4,2,4,3,2,4", "4,3");
            case "JNP-1321" -> data("INT:20", "[2,3,5,7,11,13,17,19]");
            case "JNP-1322" -> data("STRING:9,2,7,4,3;3", "4");
            case "JNP-1323" -> data("INT:84", "[2,2,3,7]");
            case "JNP-1324" -> data("STRING:1,2,3,4;2", "[[1,2],[1,3],[1,4],[2,3],[2,4],[3,4]]");
            case "JNP-1325" -> data("DOUBLE_ARRAY:2,4,6,8", "5.00 : 2.24");
            case "JNP-1326" -> data("INT:30", "[1,4,9,16,25]");
            case "JNP-1327" -> data("STRING:100;160", "[101,111,121,131,141,151]");
            case "JNP-1328" -> data("INT:12", "[[3,4,5],[6,8,10]]");
            case "JNP-1329" -> data("INT:28", "5;10,10,5,2,1");
            case "JNP-1330" -> data("STRING:1,3,5", "1,5,3");
            case "JNP-1331" -> character("lipps asvph", "hello world");
            case "JNP-1332" -> character("KEY;network", "XIRGSPU");
            case "JNP-1333" -> character("K;network", xorText("network", "K"));
            case "JNP-1334" -> character("network", Base64.getEncoder().encodeToString(
                    "network".getBytes(StandardCharsets.UTF_8)));
            case "JNP-1335" -> character("lập trình mạng/java", uri("lập trình mạng/java"));
            case "JNP-1336" -> character("MCMXCIV", "1994");
            case "JNP-1337" -> character("1994", "MCMXCIV");
            case "JNP-1338" -> character("network", "n:1,e:1,t:1,w:1,o:1,r:1,k:1");
            case "JNP-1339" -> character("{\"name\":\"judge\",\"port\":2209}",
                    "name: judge; port: 2209");
            case "JNP-1340" -> character("aabcccdd", "a2b1c3d2");
            default -> throw new IllegalArgumentException("Unsupported legacy RMI alias " + alias);
        };
    }

    private static GeneratedChallenge bytes(String payload, String answer) {
        return new GeneratedChallenge(payload, answer);
    }

    private static GeneratedChallenge data(String payload, String answer) {
        return new GeneratedChallenge(payload, answer);
    }

    private static GeneratedChallenge character(String payload, String answer) {
        return new GeneratedChallenge(payload, answer);
    }

    private static String rawBytes(int... values) {
        byte[] bytes = new byte[values.length];
        for (int index = 0; index < values.length; index++) bytes[index] = (byte) values[index];
        return new String(bytes, StandardCharsets.UTF_8);
    }

    private static String xor(byte[] input, String key) {
        byte[] keyBytes = key.getBytes(StandardCharsets.UTF_8);
        byte[] result = new byte[input.length];
        for (int index = 0; index < input.length; index++) {
            result[index] = (byte) (input[index] ^ keyBytes[index % keyBytes.length]);
        }
        return new String(result, StandardCharsets.UTF_8);
    }

    private static String xorText(String value, String key) {
        StringBuilder result = new StringBuilder();
        for (int index = 0; index < value.length(); index++) {
            result.append((char) (value.charAt(index) ^ key.charAt(index % key.length())));
        }
        return result.toString();
    }

    private static String csv(String value) {
        StringBuilder result = new StringBuilder();
        for (byte item : value.getBytes(StandardCharsets.UTF_8)) {
            if (!result.isEmpty()) result.append(',');
            result.append(Byte.toUnsignedInt(item));
        }
        return result.toString();
    }

    private static String uri(String value) {
        try {
            return new URI(null, null, value, null).toASCIIString();
        } catch (java.net.URISyntaxException exception) {
            throw new IllegalArgumentException(exception);
        }
    }

    private static List<String> range(int first, int last) {
        List<String> aliases = new ArrayList<>();
        for (int code = first; code <= last; code++) aliases.add("JNP-" + code);
        return List.copyOf(aliases);
    }
}
