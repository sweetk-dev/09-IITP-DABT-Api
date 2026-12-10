package com.sweetk.iitp.api.dto.common;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import org.springframework.data.domain.Pageable;

import java.util.List;

@Getter
@Setter
@ToString
@Schema(description = "페이징 처리된 응답 데이터")
// 항목 순서를 고정한다 — 적지 않으면 생성자 인자가 앞으로 나와 라이브러리 버전에 따라 순서가 달라진다
@JsonPropertyOrder({"content", "page", "size", "total"})
public class PageRes<T> {
    @Schema(description = "현재 페이지의 데이터 목록")
    private List<T> content;

    @Schema(description = "현재 페이지 번호", example = "1")
    private int page;

    @Schema(description = "페이지당 항목 수", example = "10")
    private int size;

    @Schema(description = "전체 항목 수", example = "100")
    private long total;

    public PageRes(List<T> content, Pageable pageable, Long total) {
        this.content = content;
        this.page = pageable.getPageNumber();
        this.size = pageable.getPageSize();
        this.total = total;
    }
}