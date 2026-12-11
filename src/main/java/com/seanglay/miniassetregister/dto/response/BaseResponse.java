package com.seanglay.miniassetregister.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.domain.Page;
import org.springframework.http.ProblemDetail;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class BaseResponse<T> {

    private boolean error;

    private T data;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    private Pagination pagination;

    public static <T> BaseResponse<T> ok(T data) {
        return new BaseResponse<>(false, data, null);
    }

    public static <T> BaseResponse<List<T>> page(Page<T> page) {
        return new BaseResponse<>(false, page.getContent(), Pagination.of(page));
    }

    public static BaseResponse<ProblemDetail> error(ProblemDetail problem) {
        return new BaseResponse<>(true, problem, null);
    }
}
