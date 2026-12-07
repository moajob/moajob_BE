package com.moajob.interest.adapter.in.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.moajob.global.security.JwtConfig;
import com.moajob.global.security.SecurityConfig;
import com.moajob.interest.application.port.in.InterestUseCase;
import com.moajob.interest.application.port.in.InterestUseCase.InterestPage;
import com.moajob.interest.application.port.in.InterestUseCase.SaveResult;
import com.moajob.interest.domain.InterestStatus;
import com.moajob.interest.domain.InterestedJob;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(InterestController.class)
@Import({SecurityConfig.class, JwtConfig.class})
class InterestControllerTest {

    private static final InterestedJob JOB = InterestedJob.save(7L, "jumpit#1", "백엔드 개발자", "당근", "서울", "신입",
            LocalDate.of(2026, 12, 20), "점핏", "https://jumpit.example/1", Instant.parse("2026-12-07T00:00:00Z"));

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    InterestUseCase useCase;

    @Test
    void save_with_hash_in_job_id_is_201_then_200() throws Exception {
        given(useCase.save(7L, "jumpit#1")).willReturn(new SaveResult(JOB, true), new SaveResult(JOB, false));

        mockMvc.perform(put("/api/interests/{jobId}", "jumpit#1").with(jwt().jwt(j -> j.subject("7"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.jobId").value("jumpit#1"))
                .andExpect(jsonPath("$.deadline").value("2026-12-20"))
                .andExpect(jsonPath("$.status").value("INTERESTED"))
                .andExpect(jsonPath("$.userId").doesNotExist());
        mockMvc.perform(put("/api/interests/{jobId}", "jumpit#1").with(jwt().jwt(j -> j.subject("7"))))
                .andExpect(status().isOk());
    }

    @Test
    void change_status_validates_value() throws Exception {
        mockMvc.perform(patch("/api/interests/{jobId}", "jumpit#1").with(jwt().jwt(j -> j.subject("7")))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"DONE\"}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(patch("/api/interests/{jobId}", "jumpit#1").with(jwt().jwt(j -> j.subject("7")))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
        verify(useCase, never()).changeStatus(anyLong(), any(), any());

        given(useCase.changeStatus(7L, "jumpit#1", InterestStatus.APPLIED)).willReturn(JOB);
        mockMvc.perform(patch("/api/interests/{jobId}", "jumpit#1").with(jwt().jwt(j -> j.subject("7")))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"APPLIED\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void list_with_status_filter_and_bad_filter() throws Exception {
        given(useCase.list(7L, InterestStatus.PREPARING, 0, 20)).willReturn(new InterestPage(List.of(JOB), 0, 20, 1));

        mockMvc.perform(get("/api/interests?status=PREPARING").with(jwt().jwt(j -> j.subject("7"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].jobId").value("jumpit#1"))
                .andExpect(jsonPath("$.totalElements").value(1));
        mockMvc.perform(get("/api/interests?status=nope").with(jwt().jwt(j -> j.subject("7"))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void delete_is_204_and_needs_token() throws Exception {
        mockMvc.perform(delete("/api/interests/{jobId}", "jumpit#1").with(jwt().jwt(j -> j.subject("7"))))
                .andExpect(status().isNoContent());
        verify(useCase).remove(7L, "jumpit#1");
        mockMvc.perform(delete("/api/interests/{jobId}", "jumpit#1")).andExpect(status().isUnauthorized());
    }
}
