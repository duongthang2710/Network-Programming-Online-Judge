package vn.edu.ptit.npoj.web.restjudge;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import tools.jackson.databind.json.JsonMapper;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import vn.edu.ptit.npoj.application.network.NetworkChallenge;
import vn.edu.ptit.npoj.application.network.NetworkJudge;
import vn.edu.ptit.npoj.domain.attempt.Verdict;
import vn.edu.ptit.npoj.domain.question.ProtocolType;

class RestBasicJudgeControllerTest {
    @Test
    void dataProfilePreservesJsonShapeAndCorrelation() throws Exception {
        var judge = mock(NetworkJudge.class);
        when(judge.begin("B21DCCN001", "Ab3dE7xY", ProtocolType.REST_DATA))
                .thenReturn(new NetworkChallenge(UUID.randomUUID(), "Rq3dE7xY", "1,2,3,4", ProtocolType.REST_DATA));
        when(judge.submitCorrelated("B21DCCN001", "Ab3dE7xY", "Rq3dE7xY", "10", ProtocolType.REST_DATA))
                .thenReturn(Verdict.ACCEPTED);
        var mvc = MockMvcBuilders.standaloneSetup(
                new RestBasicJudgeController(new RestJudgeFacade(judge, JsonMapper.builder().build()))
        ).build();

        mvc.perform(get("/api/rest/data").param("studentCode", "B21DCCN001").param("qCode", "Ab3dE7xY"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.requestId").value("Rq3dE7xY"))
                .andExpect(jsonPath("$.data[3]").value(4));
        mvc.perform(post("/api/rest/data/submit").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"studentCode\":\"B21DCCN001\",\"qCode\":\"Ab3dE7xY\",\"requestId\":\"Rq3dE7xY\",\"answer\":10}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("AC"));
        verify(judge).submitCorrelated("B21DCCN001", "Ab3dE7xY", "Rq3dE7xY", "10", ProtocolType.REST_DATA);
    }
}
