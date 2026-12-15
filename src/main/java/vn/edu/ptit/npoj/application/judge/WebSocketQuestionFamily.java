package vn.edu.ptit.npoj.application.judge;

import java.util.*;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;
import vn.edu.ptit.npoj.domain.judge.*;
import vn.edu.ptit.npoj.domain.question.ProtocolType;

@Component
public class WebSocketQuestionFamily implements QuestionHandlerFamily {
    private static final JsonMapper JSON = JsonMapper.builder().build();
    @Override public String name() { return "websocket"; }
    @Override public Collection<QuestionHandler> handlers() {
        return List.of(
                new DeclarativeQuestionHandler("Q2901", ProtocolType.WEBSOCKET, seed -> {
                    var random = new SplittableRandom(seed);
                    var values = JSON.createArrayNode(); long sum = 0;
                    for (int i = 0, n = random.nextInt(5, 15); i < n; i++) { int number = random.nextInt(-1000, 1001); values.add(number); sum += number; }
                    return new GeneratedChallenge(values.toString(), Long.toString(sum));
                }, AnswerComparators.integer()),
                new DeclarativeQuestionHandler("Q2902", ProtocolType.WEBSOCKET, seed -> {
                    var random = new SplittableRandom(seed); var word = new StringBuilder();
                    for (int i = 0, n = random.nextInt(8, 30); i < n; i++) word.append((char) ('a' + random.nextInt(26)));
                    String input = word.toString(); String answer = word.reverse().toString();
                    return new GeneratedChallenge(JSON.getNodeFactory().textNode(input).toString(), answer);
                }, AnswerComparators.exactText()),
                new DeclarativeQuestionHandler("Q2903", ProtocolType.WEBSOCKET, seed -> {
                    var random = new SplittableRandom(seed); int quantity = random.nextInt(1, 20), price = random.nextInt(100, 10000);
                    return new GeneratedChallenge(JSON.createObjectNode().put("quantity", quantity).put("unitPrice", price).toString(), Integer.toString(quantity * price));
                }, AnswerComparators.integer()));
    }
}
