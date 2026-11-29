package com.example.week01;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "app.tasks.seed-demo=false")
@AutoConfigureMockMvc
class TaskApiTest {
    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

    @Test
    void servesDashboard() throws Exception {
        mvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(forwardedUrl("index.html"));
        mvc.perform(get("/index.html"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_HTML))
                .andExpect(content().string(containsString("id=\"task-rows\"")));
    }

    @Test
    void createsReadsUpdatesAndDeletesATask() throws Exception {
        var created = mvc.perform(post("/api/tasks").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"  Prepare demo  ","description":"Review the endpoints","status":"TODO"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value("OK"))
                .andExpect(jsonPath("$.message").isString())
                .andExpect(jsonPath("$.errors").isEmpty())
                .andExpect(jsonPath("$.data.title").value("Prepare demo"))
                .andExpect(jsonPath("$.data.status").value("TODO"))
                .andReturn().getResponse();

        var task = json.readTree(created.getContentAsByteArray()).path("data");
        int id = task.path("id").intValue();
        String path = "/api/tasks/" + id;
        assertThat(created.getHeader("Location"), endsWith(path));

        mvc.perform(get("/api/tasks"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].id", hasItem(id)));
        mvc.perform(get(path))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.description").value("Review the endpoints"));
        mvc.perform(put(path).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Demo ready","status":"DONE"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(id))
                .andExpect(jsonPath("$.data.title").value("Demo ready"))
                .andExpect(jsonPath("$.data.description").value(""))
                .andExpect(jsonPath("$.data.status").value("DONE"))
                .andExpect(jsonPath("$.data.createdAt").value(task.path("createdAt").asText()));
        mvc.perform(delete(path))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));
        mvc.perform(get(path))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value("TASK_NOT_FOUND"))
                .andExpect(jsonPath("$.data").value(nullValue()));
        mvc.perform(get("/api/tasks"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isArray())
                .andExpect(jsonPath("$.data").isEmpty());
    }

    @Test
    void reportsInvalidFieldsAndMissingTasks() throws Exception {
        mvc.perform(post("/api/tasks").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":" "}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.errors.title").isString())
                .andExpect(jsonPath("$.errors.status").isString());
        mvc.perform(put("/api/tasks/999").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Demo ready","status":"DONE"}
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("TASK_NOT_FOUND"));
        mvc.perform(delete("/api/tasks/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("TASK_NOT_FOUND"));
        mvc.perform(get("/api/tasks/invalid"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_PARAMETER"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "\"UNKNOWN\""})
    void rejectsInvalidStatusValues(String statusValue) throws Exception {
        mvc.perform(post("/api/tasks").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Demo\",\"status\":" + statusValue + "}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST_BODY"));
    }

    @Test
    void validatesTaskLengthsOnUpdate() throws Exception {
        var request = json.createObjectNode()
                .put("title", "x".repeat(81))
                .put("description", "x".repeat(501))
                .put("status", "TODO");
        mvc.perform(put("/api/tasks/1").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsBytes(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.errors.title").value("任务名称最多 80 字"))
                .andExpect(jsonPath("$.errors.description").value("任务描述最多 500 字"));
    }

    @Test
    void rejectsMalformedJsonAndUnsupportedContentType() throws Exception {
        mvc.perform(post("/api/tasks").contentType(MediaType.APPLICATION_JSON).content("{"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST_BODY"));
        mvc.perform(post("/api/tasks").contentType(MediaType.TEXT_PLAIN).content("Prepare demo"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(header().string("Accept", containsString("application/json")))
                .andExpect(jsonPath("$.code").value("REQUEST_REJECTED"));
    }

    @Test
    void publishesOpenApiAndSwaggerUi() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/tasks'].get.responses['200'].content['application/json'].schema['$ref']").isString())
                .andExpect(jsonPath("$.paths['/api/tasks'].post.responses['201'].headers.Location").exists())
                .andExpect(jsonPath("$.paths['/api/tasks/{id}'].put.responses['404'].content['application/json'].schema['$ref']").isString())
                .andExpect(jsonPath("$.paths['/api/tasks/{id}'].delete.responses['204'].content").doesNotExist())
                .andExpect(jsonPath("$.components.schemas.TaskRequest.required", hasItem("title")))
                .andExpect(jsonPath("$.components.schemas.TaskRequest.required", hasItem("status")))
                .andExpect(jsonPath("$.components.schemas.TaskRequest.properties.title.maxLength").value(80));
        mvc.perform(get("/swagger-ui.html"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/swagger-ui/index.html"));
        mvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_HTML));
    }
}
