package com.moajob.global;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * docker compose는 /actuator/health로 BE가 살아 있는지 본다.
 * 배포 초기에는 SES를 아직 설정하지 않아 메일 서버에 접속할 수 없는데, 그 때문에 health가 503이 되면 안 된다.
 */
@SpringBootTest(properties = {
        "spring.mail.host=127.0.0.1",
        "spring.mail.port=1" // 아무도 듣지 않는 포트: 메일 서버 접속 실패 상황
})
@AutoConfigureMockMvc
class HealthCheckTest {

    @Autowired
    MockMvc mockMvc;

    @Test
    void 메일_서버에_접속할_수_없어도_health는_UP이다() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }
}
