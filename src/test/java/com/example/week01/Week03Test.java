package com.example.week01;

import com.example.week01.project.*;
import com.example.week01.task.TaskRequest;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class Week03Test {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired ProjectService projects;
    @Autowired JdbcTemplate db;

    @Test
    void projectLifecycle() throws Exception {
        var response = mvc.perform(post("/api/projects").contentType(APPLICATION_JSON)
                        .content("""
                                {"name":" Alpha "}
                                """))
                .andExpect(status().isCreated()).andReturn().getResponse();
        long id = json.readTree(response.getContentAsByteArray()).at("/data/id").asLong();
        String path = "/api/projects/" + id;
        mvc.perform(get(path)).andExpect(jsonPath("$.data.name").value("Alpha"));
        mvc.perform(put(path).contentType(APPLICATION_JSON).content("""
                {"name":"Beta","description":"New"}
                """)).andExpect(status().isOk());
        mvc.perform(get("/api/projects")).andExpect(jsonPath("$.data[0].description").value("New"))
                .andExpect(jsonPath("$.data[0].name").value("Beta"));
        mvc.perform(delete(path)).andExpect(status().isNoContent());
        mvc.perform(get(path)).andExpect(status().isNotFound());
    }

    @Test
    void createsLinkedPairAndProtectsParent() throws Exception {
        var response = mvc.perform(post("/api/projects/with-task").contentType(APPLICATION_JSON)
                        .content("""
                                {"project":{"name":"Release"},"firstTask":{"title":"Test","status":"TODO"}}
                                """))
                .andExpect(status().isCreated()).andReturn().getResponse();
        var data = json.readTree(response.getContentAsByteArray()).path("data");
        long id = data.at("/project/id").asLong();
        assertTrue(id > 0);
        assertEquals(id, data.at("/firstTask/projectId").asLong());
        mvc.perform(delete("/api/projects/" + id)).andExpect(status().isConflict());
        mvc.perform(put("/api/tasks/" + data.at("/firstTask/id").asLong())
                        .contentType(APPLICATION_JSON).content("""
                                {"title":"Moved","status":"DONE"}
                                """)).andExpect(status().isOk());
        mvc.perform(delete("/api/projects/" + id)).andExpect(status().isNoContent());
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void rollsBackProjectWhenTaskInsertFails() {
        // Bypass HTTP validation so the second INSERT hits the database NOT NULL constraint.
        var request = new ProjectStart(new ProjectRequest("Rollback", null),
                new TaskRequest("Invalid", null, null, null));
        long beforeProjects = count("projects");
        long beforeTasks = count("tasks");
        assertThrows(DataIntegrityViolationException.class, () -> projects.start(request));
        assertEquals(beforeProjects, count("projects"));
        assertEquals(beforeTasks, count("tasks"));
    }

    private long count(String table) {
        return db.queryForObject("SELECT COUNT(*) FROM " + table, Long.class);
    }

    @Test
    void combinesFiltersBeforePagingInDescendingOrder() throws Exception {
        long id = projects.save(null, new ProjectRequest("Sprint", null)).id();
        for (String title : new String[]{"API first", "API second", "Other"}) {
            db.update("INSERT INTO tasks(title, project_id, status) VALUES (?, ?, 'TODO')", title, id);
        }
        db.update("INSERT INTO tasks(title, project_id, status) VALUES ('API done', ?, 'DONE')", id);
        db.update("INSERT INTO tasks(title, status) VALUES ('API outside', 'TODO')");
        mvc.perform(get("/api/tasks/page").param("keyword", "API").param("projectId", String.valueOf(id))
                        .param("status", "TODO").param("page", "2").param("size", "1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.total").value(2))
                .andExpect(jsonPath("$.data.pages").value(2))
                .andExpect(jsonPath("$.data.records.length()").value(1))
                .andExpect(jsonPath("$.data.records[0].title").value("API first"));
    }

    @Test
    void nonexistentProjectIsRejected() throws Exception {
        mvc.perform(post("/api/tasks").contentType(APPLICATION_JSON).content("""
                {"title":"Orphan","status":"TODO","projectId":-1}
                """)).andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("PROJECT_NOT_FOUND"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"page=0", "size=101", "size=-1", "status=BAD"})
    void rejectsInvalidPageQuery(String query) throws Exception {
        mvc.perform(get("/api/tasks/page?" + query)).andExpect(status().isBadRequest());
    }

    @Test
    void rejectsBlankProjectName() throws Exception {
        mvc.perform(post("/api/projects").contentType(APPLICATION_JSON).content("""
                {"name":" "}
                """)).andExpect(status().isBadRequest());
    }

    @Test
    void countsAllStatusesIncludingEmptyGroups() throws Exception {
        db.update("INSERT INTO tasks(title, status) VALUES ('First', 'DONE'), ('Next', 'TODO')");
        mvc.perform(get("/api/tasks/counts")).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.DONE").value(1))
                .andExpect(jsonPath("$.data.IN_PROGRESS").value(0))
                .andExpect(jsonPath("$.data.TODO").value(1));
    }

    @Test
    void outOfRangePageIsEmpty() throws Exception {
        db.update("INSERT INTO tasks(title, status) VALUES ('Only', 'TODO')");
        mvc.perform(get("/api/tasks/page?page=2&size=1"))
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.records").isEmpty());
    }
}
