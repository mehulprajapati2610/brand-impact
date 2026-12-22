package com.brandimpact;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class DashboardTest {
 @Autowired MockMvc mvc;
 @Test void rendersDashboard() throws Exception {
  mvc.perform(get("/")).andExpect(status().isOk())
    .andExpect(content().string(containsString("DEMO DATA")))
    .andExpect(content().string(containsString("Total views")))
    .andExpect(content().string(containsString("4250")));
 }
 @Test void demoApiDoesNotPretendToBeLive() throws Exception {
  mvc.perform(get("/api/demo/report")).andExpect(status().isOk())
    .andExpect(jsonPath("$.source").value("synthetic")).andExpect(jsonPath("$.score").value(64))
    .andExpect(jsonPath("$.actions.length()").value(2));
 }
}
