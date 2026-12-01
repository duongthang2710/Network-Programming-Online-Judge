package vn.edu.ptit.npoj.transport.grpc;

import java.util.Locale;
import java.util.Map;
import java.util.Set;

import GRPC.CarrierQuote;
import GRPC.EnrollmentAnswer;
import GRPC.EnrollmentData;
import GRPC.SensorReading;
import GRPC.SensorTelemetryAnswer;
import GRPC.SensorTelemetryData;
import GRPC.ShippingQuoteAnswer;
import GRPC.ShippingQuoteData;
import GRPC.TextBatchAnswer;
import GRPC.TextBatchData;
import GRPC.TransactionRecord;
import GRPC.TransactionRiskAnswer;
import GRPC.TransactionRiskBatchData;
import GRPC.TypedJudgeRequest;
import GRPC.TypedJudgeResponse;
import GRPC.TypedJudgeServiceGrpc;
import GRPC.TypedSubmitRequest;
import GRPC.TypedSubmitResponse;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import tools.jackson.databind.json.JsonMapper;
import org.springframework.stereotype.Component;
import vn.edu.ptit.npoj.application.network.NetworkJudge;
import vn.edu.ptit.npoj.domain.attempt.Verdict;
import vn.edu.ptit.npoj.domain.question.ProtocolType;

@Component
public class GrpcTypedJudgeService extends TypedJudgeServiceGrpc.TypedJudgeServiceImplBase {
    private static final Set<ProtocolType> TYPED_PROTOCOLS = Set.of(
            ProtocolType.GRPC_DATA, ProtocolType.GRPC_CHARACTER, ProtocolType.GRPC_OBJECT);
    private final NetworkJudge judge;
    private final JsonMapper jsonMapper;

    public GrpcTypedJudgeService(NetworkJudge judge, JsonMapper jsonMapper) {
        this.judge = judge;
        this.jsonMapper = jsonMapper;
    }

    @Override
    public void requestTyped(TypedJudgeRequest request, StreamObserver<TypedJudgeResponse> observer) {
        try {
            var challenge = judge.beginOneOf(request.getStudentCode(), request.getQuestionAlias(), TYPED_PROTOCOLS);
            var node = jsonMapper.readTree(challenge.payload());
            var response = TypedJudgeResponse.newBuilder().setRequestId(challenge.requestId());
            if (challenge.protocolType() == ProtocolType.GRPC_DATA && node.has("transactions")) {
                var data = TransactionRiskBatchData.newBuilder();
                node.get("transactions").forEach(value -> data.addTransactions(TransactionRecord.newBuilder()
                        .setTransactionId(value.get("transactionId").asText()).setAmount(value.get("amount").asDouble())
                        .setCurrency(value.get("currency").asText()).setCountry(value.get("country").asText())
                        .setChargebackCount(value.get("chargebackCount").asInt()).setNewDevice(value.get("newDevice").asBoolean())));
                response.setTransactionRiskBatch(data);
            } else if (challenge.protocolType() == ProtocolType.GRPC_DATA) {
                var data = SensorTelemetryData.newBuilder().setThreshold(node.get("threshold").asDouble());
                node.get("readings").forEach(value -> data.addReadings(SensorReading.newBuilder()
                        .setSensorId(value.get("sensorId").asText()).setTimestampEpochSeconds(value.get("timestamp").asLong())
                        .setValue(value.get("value").asDouble())));
                response.setSensorTelemetry(data);
            } else if (challenge.protocolType() == ProtocolType.GRPC_CHARACTER) {
                var data = TextBatchData.newBuilder().setMode(node.get("mode").asText());
                node.get("entries").forEach(value -> data.addEntries(value.asText()));
                response.setTextBatch(data);
            } else if (node.has("quotes")) {
                var data = ShippingQuoteData.newBuilder().setOrderId(node.get("orderId").asText())
                        .setWeightKg(node.get("weightKg").asDouble()).setMaxEtaDays(node.get("maxEtaDays").asInt());
                node.get("quotes").forEach(value -> data.addQuotes(CarrierQuote.newBuilder()
                        .setCarrier(value.get("carrier").asText()).setBaseFee(value.get("baseFee").asDouble())
                        .setPerKgFee(value.get("perKgFee").asDouble()).setEtaDays(value.get("etaDays").asInt())
                        .setReliability(value.get("reliability").asDouble())));
                response.setShippingQuote(data);
            } else {
                var enrollment = EnrollmentData.newBuilder()
                    .setStudentId(node.get("studentId").asText())
                    .setGpa(node.get("gpa").asDouble())
                    .setMinGpa(node.get("minGpa").asDouble());
                node.get("completedCourses").forEach(value -> enrollment.addCompletedCourses(value.asText()));
                node.get("requiredCourses").forEach(value -> enrollment.addRequiredCourses(value.asText()));
                response.setEnrollment(enrollment);
            }
            observer.onNext(response.build());
            observer.onCompleted();
        } catch (RuntimeException exception) {
            observer.onError(Status.INVALID_ARGUMENT.withDescription(exception.getMessage()).asRuntimeException());
        }
    }

    @Override
    public void submitTyped(TypedSubmitRequest request, StreamObserver<TypedSubmitResponse> observer) {
        String canonical;
        if (request.hasTransactionRiskAnswer()) canonical = transactionRisk(request.getTransactionRiskAnswer());
        else if (request.hasSensorTelemetryAnswer()) canonical = sensorTelemetry(request.getSensorTelemetryAnswer());
        else if (request.hasTextBatchAnswer()) canonical = textBatch(request.getTextBatchAnswer());
        else if (request.hasShippingQuoteAnswer()) canonical = shippingQuote(request.getShippingQuoteAnswer());
        else if (request.hasEnrollmentAnswer()) canonical = enrollment(request.getEnrollmentAnswer());
        else {
            observer.onError(Status.INVALID_ARGUMENT.withDescription("A typed answer is required").asRuntimeException());
            return;
        }
        try {
            Verdict verdict = judge.submitCorrelatedOneOf(request.getStudentCode(),
                    request.getQuestionAlias(), request.getRequestId(), canonical, TYPED_PROTOCOLS);
            observer.onNext(TypedSubmitResponse.newBuilder()
                    .setStatus(verdict == Verdict.ACCEPTED ? "AC" : "WA")
                    .setMessage(verdict.name()).build());
            observer.onCompleted();
        } catch (RuntimeException exception) {
            observer.onError(Status.INVALID_ARGUMENT.withDescription(exception.getMessage()).asRuntimeException());
        }
    }

    private static String transactionRisk(TransactionRiskAnswer answer) {
        return String.join(",", answer.getHighRiskTransactionIdsList()) + "|" + answer.getReviewCount()
                + "|" + String.format(Locale.ROOT, "%.2f", answer.getTotalHighRiskAmount());
    }

    private static String sensorTelemetry(SensorTelemetryAnswer answer) {
        return String.format(Locale.ROOT, "%.2f|%.2f|%d",
                answer.getAverage(), answer.getP95(), answer.getAnomalyCount());
    }

    private static String textBatch(TextBatchAnswer answer) {
        String counts = answer.getCountsMap().entrySet().stream().filter(entry -> entry.getValue() > 0)
                .sorted(Map.Entry.comparingByKey()).map(entry -> entry.getKey() + "=" + entry.getValue())
                .collect(java.util.stream.Collectors.joining(","));
        return String.join(",", answer.getValuesList()) + "|" + counts;
    }

    private static String shippingQuote(ShippingQuoteAnswer answer) {
        return answer.getCarrier() + "|" + String.format(Locale.ROOT, "%.2f", answer.getTotalFee())
                + "|" + answer.getEtaDays();
    }

    private static String enrollment(EnrollmentAnswer answer) {
        return answer.getEligible() + "|" + String.join(",", answer.getMissingCoursesList())
                + "|" + String.format(Locale.ROOT, "%.2f", answer.getGpaGap());
    }
}
