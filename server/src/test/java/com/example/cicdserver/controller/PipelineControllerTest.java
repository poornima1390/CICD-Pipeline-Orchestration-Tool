package com.example.cicdserver.controller;

import com.example.cicdserver.dto.JobStatusUpdate;
import com.example.cicdserver.dto.RunRequest;
import com.example.cicdserver.dto.RunStatusCliDto;
import com.example.cicdserver.dto.RunStatusUpdate;
import com.example.cicdserver.dto.StageStatusUpdate;
import com.example.cicdserver.service.PipelineQueryService;
import com.example.cicdserver.service.PipelineService;
import com.example.cicdserver.service.ReportService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDateTime;

import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class PipelineControllerTest {

    private MockMvc mockMvc;

    @Mock
    private PipelineService pipelineService;

    @Mock
    private ReportService reportService;

    @Mock
    private PipelineQueryService queryService;

    @InjectMocks
    private PipelineController controller;

    private final ObjectMapper mapper = new ObjectMapper();

    @BeforeEach
    void setup() {
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    void startPipelineShouldCreateRunAndReturnQueuedResponse() throws Exception {
        RunRequest req = new RunRequest();
        req.setPipelineName("pipeline.yaml");
        req.setPipelineYaml(null);
        req.setBranch("main");
        req.setCommit("abc123");
        req.setProjectRoot("/workspace");

        when(pipelineService.createAndDispatchRun(any(RunRequest.class))).thenReturn(42L);

        mockMvc.perform(post("/api/run")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.runId", is(42)))
                .andExpect(jsonPath("$.status", is("QUEUED")));

        verify(pipelineService).createAndDispatchRun(any(RunRequest.class));
    }

    @Test
    void updateRunStatusShouldDelegateToService() throws Exception {
        RunStatusUpdate upd = new RunStatusUpdate("RUNNING", "ok");

        mockMvc.perform(post("/api/run/1/status")
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(upd)))
                .andExpect(status().isOk());

        verify(pipelineService).updateRunStatus(eq(1L), any(RunStatusUpdate.class));
    }

    @Test
    void updateJobStatusShouldDelegateToService() throws Exception {
        JobStatusUpdate upd = new JobStatusUpdate("compile", "build", "SUCCESS", "log", 10L, Boolean.FALSE);

        mockMvc.perform(post("/api/run/1/job")
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(upd)))
                .andExpect(status().isOk());

        verify(pipelineService).upsertJob(eq(1L), any(JobStatusUpdate.class));
    }

    @Test
    void updateStageStatusShouldDelegateToService() throws Exception {
        StageStatusUpdate upd = new StageStatusUpdate("build", "RUNNING");

        mockMvc.perform(post("/api/run/1/stage")
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(upd)))
                .andExpect(status().isOk());

        verify(pipelineService).upsertStage(eq(1L), any(StageStatusUpdate.class));
    }

    @Test
    void healthShouldReturnOkMessage() throws Exception {
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(content().string("Server is up and running"));
    }

    @Test
    void getRunStatusShouldReturnDtoFromQueryService() throws Exception {
        long runId = 100L;
        RunStatusCliDto dto = RunStatusCliDto.builder()
                .runId(runId)
                .pipeline("p")
                .runNo(1)
                .status("RUNNING")
                .message("ok")
                .startedAt(LocalDateTime.now().toString())
                .build();

        when(queryService.getRunStatus(runId)).thenReturn(dto);

        mockMvc.perform(get("/api/run/100/status"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.runId", is((int) runId)))
                .andExpect(jsonPath("$.status", is("RUNNING")));
    }
}

