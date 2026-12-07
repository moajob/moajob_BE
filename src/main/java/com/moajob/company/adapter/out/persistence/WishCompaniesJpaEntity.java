package com.moajob.company.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.List;

/** 회원당 한 행(user_id가 기본 키). 최대 10개뿐이고 순서가 의미 있어 JSON 배열 한 칸에 둔다. */
@Entity
@Table(name = "wish_companies")
class WishCompaniesJpaEntity {

    @Id
    @Column(name = "user_id")
    private Long userId;

    @Convert(converter = JsonColumns.StringList.class)
    @Column(name = "companies", nullable = false, length = 2000)
    private List<String> companies;

    protected WishCompaniesJpaEntity() {
    }

    WishCompaniesJpaEntity(Long userId, List<String> companies) {
        this.userId = userId;
        this.companies = companies;
    }

    void replace(List<String> companies) {
        this.companies = companies;
    }

    List<String> companies() {
        return companies;
    }
}
