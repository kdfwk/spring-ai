package com.example.tools;

import com.baomidou.mybatisplus.extension.conditions.query.QueryChainWrapper;
import com.example.entity.Course;
import com.example.entity.CourseReservation;
import com.example.entity.School;
import com.example.entity.query.CourseQuery;
import com.example.service.CourseReservationService;
import com.example.service.CourseService;
import com.example.service.SchoolService;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.util.List;
@RequiredArgsConstructor
@Component
public class CourseTools {
    private final CourseService courseService;
    private final SchoolService schoolService;
    private final CourseReservationService courseReservationService;
    @Tool(description = "查询课程列表，支持按类型、学历要求和排序条件筛选")
    public List<Course> queryCourse(@ToolParam(description = "查询的条件，包括课程类型、学历要求和排序方式",required = false) CourseQuery query) {
       if (query == null) {
           return courseService.list();
       }
       QueryChainWrapper<Course> wrapper = courseService.query().eq(query.getType() != null, "type", query.getType())
               .le(query.getEdu() != null, "edu", query.getEdu());
       if (query.getSorts() != null && !query.getSorts().isEmpty()) {
           for (CourseQuery.Sort sort : query.getSorts()) {
               wrapper.orderBy(true, sort.getAsc(), sort.getField());
           }
       }
       return wrapper.list();
   }
   @Tool(description = "查询学校列表")
    public List<School> querySchool() {

        return schoolService.list();
   }
   @Tool(description = "创建课程预约,返回预约单号")
   public Integer createCourseReservation(
           @ToolParam(description = "课程预约信息") String course,
           @ToolParam(description = "预约校区") String school,
           @ToolParam(description = "学生姓名") String studentName,
           @ToolParam(description = "手机号码") String contactInfo,
           @ToolParam(description = "备注",required = false)String remark) {

       CourseReservation reservation = new CourseReservation();
       reservation.setCourse(course);
       reservation.setSchool(school);
       reservation.setStudentName(studentName);
       reservation.setContactInfo(contactInfo);
       reservation.setRemark(remark);
       courseReservationService.save(reservation);

       return reservation.getId();
   }



}
