package cs2103;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class ApiTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    private String csv(boolean alterFuture) {
        StringBuilder text = new StringBuilder("Date,Open,High,Low,Close,Volume\n");
        for (int i = 0; i < 100; i++) {
            double price = alterFuture && i >= 80 ? 10 : 100 + i;
            text.append(CoreTest.DAY.plusDays(i)).append(',').append(price).append(',').append(price)
                .append(',').append(price).append(',').append(price).append(",100\n");
        }
        return text.toString();
    }
    private String upload(boolean altered) throws Exception {
        var file = new MockMultipartFile("files", "TEST.csv", "text/csv", csv(altered).getBytes(StandardCharsets.UTF_8));
        String body = mvc.perform(multipart("/api/datasets").file(file)).andExpect(status().isCreated())
            .andExpect(jsonPath("$.assets[0].rows").value(100)).andReturn().getResponse().getContentAsString();
        return json.readTree(body).get("id").asText();
    }
    private Map<String, Object> request(String id, String strategy) {
        Map<String, Object> request = new HashMap<>();
        request.put("datasetId", id); request.put("strategy", strategy);
        request.put("startDate", CoreTest.DAY.plusDays(60).toString());
        request.put("endDate", CoreTest.DAY.plusDays(99).toString());
        request.put("trainingEndDate", CoreTest.DAY.plusDays(59).toString());
        return request;
    }
    @Test void importsRunsEveryStrategyAndDeletes() throws Exception {
        String id = upload(false);
        mvc.perform(get("/api/health")).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("UP"));
        mvc.perform(get("/api/datasets/" + id)).andExpect(status().isOk());
        for (String strategy : List.of("BUY_AND_HOLD", "MOVING_AVERAGE", "MACHINE_LEARNING")) {
            mvc.perform(post("/api/backtests").contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(request(id, strategy))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.result.values.length()").value(40))
                .andExpect(jsonPath("$.buyAndHold.trades.length()").value(1))
                .andExpect(jsonPath("$.result.totalReturn").isNumber());
        }
        mvc.perform(delete("/api/datasets/" + id)).andExpect(status().isNoContent());
        mvc.perform(get("/api/datasets/" + id)).andExpect(status().isNotFound());
    }
    @Test void rejectsInvalidRequestsAndAtomicImport() throws Exception {
        String id = upload(false);
        Map<String, Object> request = request(id, "MACHINE_LEARNING");
        request.put("trainingEndDate", request.get("startDate"));
        mvc.perform(post("/api/backtests").contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(request)))
            .andExpect(status().isBadRequest()).andExpect(jsonPath("$.detail").exists());
        request.put("initialCash", -1);
        mvc.perform(post("/api/backtests").contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(request)))
            .andExpect(status().isBadRequest());
        int count = json.readTree(mvc.perform(get("/api/datasets")).andReturn().getResponse().getContentAsString()).size();
        mvc.perform(multipart("/api/datasets")
            .file(new MockMultipartFile("files", "GOOD.csv", "text/csv", csv(false).getBytes(StandardCharsets.UTF_8)))
            .file(new MockMultipartFile("files", "BAD.csv", "text/csv", "invalid".getBytes(StandardCharsets.UTF_8))))
            .andExpect(status().isBadRequest());
        assertEquals(count, json.readTree(mvc.perform(get("/api/datasets")).andReturn().getResponse().getContentAsString()).size());
    }
    @Test void trainingAndEarlierPredictionsDoNotUseFuturePrices() throws Exception {
        var original = request(upload(false), "MACHINE_LEARNING");
        var changed = request(upload(true), "MACHINE_LEARNING");
        var a = json.readTree(mvc.perform(post("/api/backtests").contentType(MediaType.APPLICATION_JSON)
            .content(json.writeValueAsString(original))).andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        var b = json.readTree(mvc.perform(post("/api/backtests").contentType(MediaType.APPLICATION_JSON)
            .content(json.writeValueAsString(changed))).andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertEquals(39, a.get("trainingSamples").asInt());
        assertEquals(a.get("trainingSamples"), b.get("trainingSamples"));
        for (int i = 0; i < 20; i++) assertEquals(a.at("/result/values/" + i), b.at("/result/values/" + i));
    }
    @Test void handlesMalformedQuotedCsvAndUtf8Bom() throws Exception {
        mvc.perform(multipart("/api/datasets").file(new MockMultipartFile("files", "BOM.csv", "text/csv",
            ("\uFEFF" + csv(false)).getBytes(StandardCharsets.UTF_8)))).andExpect(status().isCreated());
        mvc.perform(multipart("/api/datasets").file(new MockMultipartFile("files", "BAD.csv", "text/csv",
            "Date,Open,High,Low,Close,Volume\n\"unterminated".getBytes(StandardCharsets.UTF_8))))
            .andExpect(status().isBadRequest()).andExpect(jsonPath("$.detail").exists());
    }
}
