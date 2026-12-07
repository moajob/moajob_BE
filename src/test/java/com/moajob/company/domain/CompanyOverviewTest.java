package com.moajob.company.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class CompanyOverviewTest {

    @Test
    void sample_job_keeps_only_http_links() {
        assertThat(new CompanyOverview.SampleJob("a", "t", " https://x.example/1 ").url()).isEqualTo("https://x.example/1");
        assertThat(new CompanyOverview.SampleJob("a", "t", "javascript:alert(1)").url()).isNull();
        assertThat(new CompanyOverview.SampleJob("a", "t", "").url()).isNull();
    }
}
