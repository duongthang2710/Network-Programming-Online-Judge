package vn.edu.ptit.npoj.application.judge;

import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;
import java.util.function.LongFunction;
import java.util.stream.Collectors;
import java.util.zip.CRC32;

import org.springframework.stereotype.Component;
import vn.edu.ptit.npoj.domain.judge.AnswerComparators;
import vn.edu.ptit.npoj.domain.judge.GeneratedChallenge;
import vn.edu.ptit.npoj.domain.judge.QuestionHandler;
import vn.edu.ptit.npoj.domain.question.ProtocolType;
import vn.edu.ptit.npoj.transport.tcp.TcpCharacterServer;
import vn.edu.ptit.npoj.transport.tcp.TcpDataServer;

/** Built-in compatibility profiles for the original PTIT socket question bank. */
@Component
public class LegacySocketQuestionFamily implements QuestionHandlerFamily {
    private static final Map<ProtocolType, List<String>> ALIASES = Map.ofEntries(
            Map.entry(ProtocolType.TCP_BYTE_RAW,
                    List.of("JNP-700", "JNP-701", "JNP-702", "JNP-704", "JNP-705", "JNP-982", "JNP-994")),
            Map.entry(ProtocolType.TCP_CHARACTER,
                    List.of("JNP-600", "JNP-721", "JNP-915", "JNP-916", "JNP-989", "JNP-990", "JNP-1447", "JNP-1448")),
            Map.entry(ProtocolType.TCP_DATA,
                    List.of("JNP-800", "JNP-914", "JNP-981", "JNP-988", "JNP-995", "JNP-996", "JNP-1446")),
            Map.entry(ProtocolType.TCP_GZIP,
                    List.of("JNP-1441", "JNP-1442", "JNP-1443", "JNP-1444", "JNP-1445")),
            Map.entry(ProtocolType.TCP_NIO,
                    List.of("JNP-1451", "JNP-1452", "JNP-1453", "JNP-1454", "JNP-1455")),
            Map.entry(ProtocolType.UDP_DATA,
                    List.of("JNP-801", "JNP-802", "JNP-934", "JNP-987", "JNP-991", "JNP-992", "JNP-997", "JNP-999", "JNP-1450")),
            Map.entry(ProtocolType.UDP_STRING,
                    List.of("JNP-803", "JNP-935", "JNP-936", "JNP-993", "JNP-998"))
    );

    @Override public String name() { return "legacy-socket"; }

    @Override
    public Collection<QuestionHandler> handlers() {
        List<QuestionHandler> handlers = new ArrayList<>();
        ALIASES.forEach((protocol, aliases) -> aliases.forEach(alias -> handlers.add(
                new DeclarativeQuestionHandler(alias, protocol, generator(alias),
                        AnswerComparators.exactText()))));
        return List.copyOf(handlers);
    }

    private static LongFunction<GeneratedChallenge> generator(String alias) {
        return seed -> generate(alias, new SplittableRandom(seed));
    }

    private static GeneratedChallenge generate(String alias, SplittableRandom random) {
        return switch (alias) {
            case "JNP-600" -> challenge(
                    "ptit.edu, example.com, fit.edu, portal.vn",
                    "ptit.edu, fit.edu"
            );
            case "JNP-700" -> challenge("2|5|9|11", "27");
            case "JNP-701" -> challenge("1,3,9,19,33,20", "1,19,20");
            case "JNP-702" -> challenge("1,3,9,19,33,20", "20,5");
            case "JNP-704" -> challenge("3,1,2,5,4,7", "1,2,4,7;4");
            case "JNP-705" -> challenge("abcaefgh", "bcaefgh;7");
            case "JNP-721" -> challenge("a2bca2b", "a:2,2:2,b:2,");
            case "JNP-800" -> challenge(TcpDataServer.LEGACY_PAIR_PREFIX + "7,9", "16;63");
            case "JNP-801" -> challenge("8;1,2,4,6,8", "3,5,7");
            case "JNP-802" -> challenge("7;1,2,2,4,6", "3,5,7");
            case "JNP-803" -> challenge("networkprogramming", "r:6,9,12,");
            case "JNP-914" -> challenge(TcpDataServer.LEGACY_CAESAR_PREFIX + "khoor zruog;3",
                    "hello world");
            case "JNP-915", "JNP-935" -> challenge("a1!bA-a-c2B", "abAcB");
            case "JNP-916" -> challenge(TcpCharacterServer.INPUT_LINES_PREFIX + "network"
                    + TcpCharacterServer.LINE_SEPARATOR + "work", "neta");
            case "JNP-936" -> challenge("network;work", "neta");
            case "JNP-934" -> challenge("Khoor Zruog;3", "Hello World");
            case "JNP-981" -> challenge("1,2,3,4,5,6,1,6", "0.25,0.125,0.125,0.125,0.125,0.25");
            case "JNP-982" -> challenge("5,2,1,4,3", "[2, 4];[1, 3, 5]");
            case "JNP-987" -> challenge("8,2,5,1,9,3", "8;2");
            case "JNP-988" -> challenge("2,4,6,8", "20;5.0;5.0");
            case "JNP-989" -> challenge(TcpCharacterServer.TWO_ANSWER_LINES_PREFIX
                    + "lap trinh mang may tinh", "trinh;4");
            case "JNP-990" -> challenge("Java socket RMI api", "Java RMI api socket");
            case "JNP-991" -> challenge("987654", "39");
            case "JNP-992" -> challenge("8", "2,3,5,7,11,13,17,19");
            case "JNP-993" -> challenge("aaaaazzbbbccd", "5a2z3b2c1d");
            case "JNP-994" -> challenge("7", "7 22 11 34 17 52 26 13 40 20 10 5 16 8 4 2 1;17");
            case "JNP-995" -> challenge(TcpDataServer.LEGACY_SINGLE_INT_PREFIX + "42", "101010");
            case "JNP-996" -> challenge(TcpDataServer.LEGACY_SINGLE_INT_PREFIX + "42", "101010;2A");
            case "JNP-997" -> challenge("pear,fig,banana,apple", "apple,banana,fig,pear");
            case "JNP-998" -> challenge("101101;11011", "72");
            case "JNP-999" -> challenge("3;1,3,-1,-3,5,3,6,7", "3,3,5,5,6,7");
            case "JNP-1441" -> challenge("  Hello,   NETWORK! 2026  ", "hello network 2026");
            case "JNP-1442" -> crcWords("socket judge network");
            case "JNP-1443" -> reverseBase64("network judge");
            case "JNP-1444" -> challenge("socket2026", "0226cekost");
            case "JNP-1445" -> utf8Envelope("Lập trình mạng");
            case "JNP-1446" -> challenge(TcpDataServer.LEGACY_BLOCK_PREFIX
                            + "3;1,2,3,4,5,6,7,8", "3,2,1,6,5,4,8,7");
            case "JNP-1447" -> challenge("network tcp a judge socket", "a, tcp, judge, socket, network");
            case "JNP-1448" -> challenge("book keeper", "ko2b re2pek");
            case "JNP-1450" -> bigIntegerPair(random);
            case "JNP-1451" -> challenge("GET /judge?id=42 " + Q1561Handler.FRAME_SEPARATOR
                            + "HTTP/1.1\r\nHost: ex" + Q1561Handler.FRAME_SEPARATOR
                            + "ample.edu\r\n\r\n",
                    "GET;/judge?id=42;example.edu");
            case "JNP-1452" -> challenge("name=network%20" + Q1561Handler.FRAME_SEPARATOR
                            + "judge&code=JNP%2D1452",
                    "code=JNP-1452;name=network judge");
            case "JNP-1453" -> challenge("ip=10.0.0.8;method=" + Q1561Handler.FRAME_SEPARATOR
                            + "GET;path=/api/judge;" + Q1561Handler.FRAME_SEPARATOR + "status=200",
                    "ip=10.0.0.8;path=/api/judge;status=200");
            case "JNP-1454" -> challenge("A01,CREATE,OK|A02,UPDATE,FAIL"
                            + Q1561Handler.FRAME_SEPARATOR + "A03,DELETE,OK|A04,READ,FAIL",
                    "OK=A01,A03;FAIL=A02,A04");
            case "JNP-1455" -> challenge("{\"event\":\"sub" + Q1561Handler.FRAME_SEPARATOR
                            + "mit\",\"user\":\"B21\",\"ok\":true}",
                    "event=submit;user=B21;ok=1");
            default -> throw new IllegalArgumentException("Unsupported legacy socket alias " + alias);
        };
    }

    private static GeneratedChallenge crcWords(String payload) {
        String answer = Arrays.stream(payload.split(" ")).map(value -> Long.toUnsignedString(crc(value)))
                .collect(Collectors.joining(","));
        return challenge(payload, answer);
    }

    private static GeneratedChallenge reverseBase64(String payload) {
        String reversed = new StringBuilder(payload).reverse().toString();
        return challenge(payload, reversed + "|" + Base64.getEncoder()
                .encodeToString(reversed.getBytes(StandardCharsets.UTF_8)));
    }

    private static GeneratedChallenge utf8Envelope(String payload) {
        byte[] bytes = payload.getBytes(StandardCharsets.UTF_8);
        return challenge(payload, bytes.length + "#" + Long.toUnsignedString(crc(payload)) + "#" + payload);
    }

    private static GeneratedChallenge bigIntegerPair(SplittableRandom random) {
        String firstText = decimalDigits(random, random.nextInt(25, 51));
        String secondText = decimalDigits(random, random.nextInt(20, 41));
        BigInteger first = new BigInteger(firstText);
        BigInteger second = new BigInteger(secondText);
        return challenge(firstText + ";" + secondText,
                first.add(second) + "," + first.subtract(second));
    }

    private static String decimalDigits(SplittableRandom random, int length) {
        StringBuilder value = new StringBuilder(length);
        for (int index = 0; index < length; index++) value.append(random.nextInt(10));
        return value.toString();
    }

    private static long crc(String value) {
        CRC32 crc = new CRC32();
        crc.update(value.getBytes(StandardCharsets.UTF_8));
        return crc.getValue();
    }

    private static GeneratedChallenge challenge(String payload, String answer) {
        return new GeneratedChallenge(payload, answer);
    }
}
