package com.example.entity.query;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;
import lombok.Data;
import java.util.List;

@Data
public class CourseQuery {
    // 课程类型：编程、设计、自媒体、其它
    @JsonPropertyDescription("课程类型：编程、设计、自媒体、其它")
    private String type;
    // 学历要求：0-无、1-初中、2-高中、3-大专、4-本科及本科以上
    @JsonPropertyDescription("学历要求：0-无、1-初中、2-高中、3-大专、4-本科及本科以上")
    private Integer edu;
    // 排序方式
    @JsonPropertyDescription("排序方式")
    private List<Sort> sorts;

    @Data
    public static class Sort {
        // 排序字段: price或duration
        @JsonPropertyDescription("排序字段: price或duration")
        private String field;
        // 是否是升序: true/false
        @JsonPropertyDescription("是否是升序: true/false")
        private Boolean asc;
    }
}
