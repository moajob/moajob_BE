package com.moajob.ai.application.port.out;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;

/** POST /ai/companies 응답. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record AiCompanyReadiness(List<AiCompanyOverview> companies) {

    public AiCompanyReadiness {
        companies = companies == null ? List.of() : List.copyOf(companies);
    }
}
