package vn.edu.ptit.npoj.web.system;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import vn.edu.ptit.npoj.config.ApplicationProperties;

class SystemInfoControllerTest {

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        var properties = new ApplicationProperties("NPOJ", "test", "localhost", "36.50.135.242");
        mockMvc = MockMvcBuilders.standaloneSetup(new SystemInfoController(properties)).build();
    }

    @Test
    void returnsPublicSystemInformation() throws Exception {
        mockMvc.perform(get("/api/v1/system/info"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("NPOJ"))
                .andExpect(jsonPath("$.version").value("test"))
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.publicHost").value("localhost"))
                .andExpect(jsonPath("$.ptitWsdlHost").value("36.50.135.242"));
    }
}

