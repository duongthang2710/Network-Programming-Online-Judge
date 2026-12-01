package vn.edu.ptit.npoj.web.restjudge;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import tools.jackson.databind.json.JsonMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import vn.edu.ptit.npoj.application.network.NetworkChallenge;
import vn.edu.ptit.npoj.application.network.NetworkJudge;
import vn.edu.ptit.npoj.domain.attempt.Verdict;
import vn.edu.ptit.npoj.domain.question.ProtocolType;

class RestAdvancedJudgeControllerTest {
    private final NetworkJudge judge = mock(NetworkJudge.class);
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.standaloneSetup(
                new RestAdvancedJudgeController(judge, JsonMapper.builder().build())).build();
    }

    @Test
    void methodProfileAcceptsPutAndPatchWithEtag() throws Exception {
        when(judge.submitCorrelated("B21DCCN001", "Ab3dE7xY", "Rq3dE7xY", "done", ProtocolType.REST_METHOD))
                .thenReturn(Verdict.ACCEPTED);
        when(judge.submitCorrelated("B21DCCN001", "Ab3dE7xY", "Rq3dE7xY",
                "done|W/\"ticket-v2\"", ProtocolType.REST_METHOD)).thenReturn(Verdict.ACCEPTED);
        String body = "{\"studentCode\":\"B21DCCN001\",\"qCode\":\"Ab3dE7xY\",\"answer\":{\"status\":\"done\"}}";
        mvc.perform(put("/api/rest/method/Rq3dE7xY").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("AC"));
        mvc.perform(patch("/api/rest/method/Rq3dE7xY").header("If-Match", "W/\"ticket-v2\"")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("AC"));
    }

    @Test
    void headerProfileRequiresChecksumRoundTrip() throws Exception {
        String checksum = "a".repeat(64);
        when(judge.begin("B21DCCN001", "Ab3dE7xY", ProtocolType.REST_HEADER))
                .thenReturn(new NetworkChallenge(UUID.randomUUID(), "Rq3dE7xY", checksum + "\u001f1,2,3", ProtocolType.REST_HEADER));
        mvc.perform(get("/api/rest/header").param("studentCode", "B21DCCN001").param("qCode", "Ab3dE7xY"))
                .andExpect(status().isOk()).andExpect(header().string("X-Checksum", checksum))
                .andExpect(jsonPath("$.data[2]").value(3));
    }

    @Test
    void pathProfileBindsProductAndCurrencyFromUrl() throws Exception {
        when(judge.submitCorrelated("B21DCCN001", "Ab3dE7xY", "Rq3dE7xY", "1|USD", ProtocolType.REST_PATH))
                .thenReturn(Verdict.ACCEPTED);
        mvc.perform(get("/api/rest/path/1").param("studentCode", "B21DCCN001")
                        .param("qCode", "Ab3dE7xY").param("requestId", "Rq3dE7xY").param("currency", "USD"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("AC"));
        verify(judge).submitCorrelated("B21DCCN001", "Ab3dE7xY", "Rq3dE7xY", "1|USD", ProtocolType.REST_PATH);
    }

    @Test
    void signatureProfileBindsHeaderToUppercaseStudentCode() throws Exception {
        String signature = "a".repeat(64);
        when(judge.submitCorrelated("b21dccn001", "Ab3dE7xY", "Rq3dE7xY",
                signature + "|B21DCCN001", ProtocolType.REST_HEADER)).thenReturn(Verdict.ACCEPTED);
        String body = "{\"studentCode\":\"b21dccn001\",\"qCode\":\"Ab3dE7xY\",\"requestId\":\"Rq3dE7xY\"}";
        mvc.perform(post("/api/rest/header/submit").header("X-Signature", signature)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("AC"));
    }

    @Test
    void advancedHeaderAcceptsAnswerFromJsonBody() throws Exception {
        String checksum = "1a2b3c4d";
        when(judge.submitCorrelated("B21DCCN001", "Ab3dE7xY", "Rq3dE7xY",
                checksum, ProtocolType.REST_HEADER)).thenReturn(Verdict.ACCEPTED);
        String body = "{\"studentCode\":\"B21DCCN001\",\"qCode\":\"Ab3dE7xY\","
                + "\"requestId\":\"Rq3dE7xY\",\"answer\":\"" + checksum + "\"}";
        mvc.perform(post("/api/rest/header/submit").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("AC"));
    }

    @Test
    void advancedPathAcceptsAnswerFromJsonBody() throws Exception {
        when(judge.submitCorrelated("B21DCCN001", "Ab3dE7xY", "Rq3dE7xY",
                "R5", ProtocolType.REST_PATH)).thenReturn(Verdict.ACCEPTED);
        String body = "{\"studentCode\":\"B21DCCN001\",\"qCode\":\"Ab3dE7xY\","
                + "\"requestId\":\"Rq3dE7xY\",\"answer\":\"R5\"}";
        mvc.perform(post("/api/rest/path/submit").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("AC"));
    }
}
