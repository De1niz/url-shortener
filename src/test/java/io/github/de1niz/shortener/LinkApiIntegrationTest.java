package io.github.de1niz.shortener;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class LinkApiIntegrationTest {

    @Autowired
    private MockMvc mvc;

    @Test
    void shortenFollowAndCountClicks() throws Exception {
        String body = mvc.perform(post("/api/links").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"url\": \"https://github.com/De1niz\"}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", startsWith("http://localhost:8080/")))
                .andExpect(jsonPath("$.targetUrl").value("https://github.com/De1niz"))
                .andReturn().getResponse().getContentAsString();
        String code = JsonPath.read(body, "$.code");

        mvc.perform(get("/" + code).header("Referer", "https://www.linkedin.com/feed/"))
                .andExpect(status().isFound())
                .andExpect(header().string("Location", "https://github.com/De1niz"));
        mvc.perform(get("/" + code))
                .andExpect(status().isFound());

        mvc.perform(get("/api/links/" + code + "/stats"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalClicks").value(2))
                .andExpect(jsonPath("$.last7Days", hasSize(1)))
                .andExpect(jsonPath("$.last7Days[0].clicks").value(2))
                .andExpect(jsonPath("$.topReferrers", hasSize(2)));
    }

    @Test
    void customAliasesWorkOnceOnly() throws Exception {
        mvc.perform(post("/api/links").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"url\": \"https://example.com\", \"alias\": \"my-site\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value("my-site"));

        mvc.perform(get("/my-site")).andExpect(header().string("Location", "https://example.com"));

        mvc.perform(post("/api/links").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"url\": \"https://example.org\", \"alias\": \"my-site\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void invalidInputIsRejected() throws Exception {
        mvc.perform(post("/api/links").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"url\": \"javascript:alert(1)\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/links").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"url\": \"https://example.com\", \"alias\": \"no spaces!\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.alias").exists());
    }

    @Test
    void unknownCodesAreNotFound() throws Exception {
        mvc.perform(get("/doesNotExist")).andExpect(status().isNotFound());
        mvc.perform(get("/api/links/doesNotExist/stats")).andExpect(status().isNotFound());
    }

    @Test
    void theRedirectDoesNotSwallowTheApiDocs() throws Exception {
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk());
    }
}
