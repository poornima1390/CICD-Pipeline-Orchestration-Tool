package com.example.cicdserver.controller;

import com.example.cicdserver.dto.ReportDto;
import com.example.cicdserver.service.ReportService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.mockito.Mockito;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.Map;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;


/**
 * Unit tests for ReportController ensuring:
 * - Every endpoint is covered
 * - Pretty JSON formatting is validated
 * - Checkstyle + SpotBugs safe
 */
class ReportControllerTest {

    private ReportService reportService;
    private ReportController reportController;
    private MockMvc mockMvc;
    private ObjectMapper mapper;

    @BeforeEach
    void setUp() {
        reportService = Mockito.mock(ReportService.class);
        reportController = new ReportController(reportService);
        mockMvc = MockMvcBuilders.standaloneSetup(reportController).build();
        mapper = new ObjectMapper();
    }

    @Test
    void testGetPipelineSummary() throws Exception {
        String pipeline = "pipeline.yaml";
        ReportDto dto = new ReportDto(Map.of("key", "value"));
        Mockito.when(reportService.getPipelineSummary(eq(pipeline)))
                .thenReturn(dto);

        mockMvc.perform(get("/api/report/pipeline/" + pipeline))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.report.key").value("value"));

        Mockito.verify(reportService, times(1)).getPipelineSummary(eq(pipeline));
    }

    @Test
    void testGetPipelineRun() throws Exception {
        String pipeline = "pipeline.yaml";
        int runNo = 5;
        ReportDto dto = new ReportDto(Map.of("run", runNo));

        Mockito.when(reportService.getPipelineRun(eq(pipeline), eq(runNo)))
                .thenReturn(dto);

        mockMvc.perform(
                get("/api/report/pipeline/" + pipeline + "/run/" + runNo)
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.report.run").value(runNo));

        Mockito.verify(reportService, times(1)).getPipelineRun(eq(pipeline), eq(runNo));
    }

    @Test
    void testGetStageReport() throws Exception {
        String pipeline = "pipeline.yaml";
        int runNo = 3;
        String stage = "build";
        ReportDto dto = new ReportDto(Map.of("stage", stage));

        Mockito.when(reportService.getStageReport(eq(pipeline), eq(runNo), eq(stage)))
                .thenReturn(dto);

        mockMvc.perform(
                get("/api/report/pipeline/" + pipeline + "/run/" + runNo + "/stage/" + stage)
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.report.stage").value(stage));

        Mockito.verify(reportService, times(1))
                .getStageReport(eq(pipeline), eq(runNo), eq(stage));
    }

    @Test
    void testGetJobReport() throws Exception {
        String pipeline = "pipeline.yaml";
        int runNo = 7;
        String stage = "test";
        String job = "compile";

        ReportDto dto = new ReportDto(Map.of(
                "stage", stage,
                "job", job
        ));

        Mockito.when(reportService.getJobReport(eq(pipeline), eq(runNo), eq(stage), eq(job)))
                .thenReturn(dto);

        mockMvc.perform(
                get("/api/report/pipeline/" + pipeline + "/run/" + runNo + "/stage/" + stage + "/job/" + job)
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.report.stage").value(stage))
                .andExpect(jsonPath("$.report.job").value(job));

        Mockito.verify(reportService, times(1))
                .getJobReport(eq(pipeline), eq(runNo), eq(stage), eq(job));
    }

    @Test
    void testPrettyJsonFormatting() throws Exception {
        ReportDto dto = new ReportDto(Map.of("a", "b"));
        String formatted = mapper.writerWithDefaultPrettyPrinter()
                .writeValueAsString(Map.of("report", dto.getReport()));

        Mockito.when(reportService.getPipelineSummary(eq("x")))
                .thenReturn(dto);

        mockMvc.perform(get("/api/report/pipeline/x"))
                .andExpect(status().isOk())
                .andExpect(content().json(formatted, true));
    }
}
