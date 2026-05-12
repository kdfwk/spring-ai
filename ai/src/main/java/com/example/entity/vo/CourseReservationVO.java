package com.example.entity.vo;

import com.example.entity.Course;
import com.example.entity.CourseReservation;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 课程预约综合信息VO
 * 用于组合展示课程信息和预约信息
 */
@Data
@NoArgsConstructor
public class CourseReservationVO {
    
    /**
     * 课程信息
     */
    private Course course;
    
    /**
     * 预约信息
     */
    private CourseReservation reservation;
    
    /**
     * 校区名称（来自预约信息中的school字段）
     */
    private String schoolName;
    
    /**
     * 构造函数，从Course和CourseReservation创建VO
     */
    public CourseReservationVO(Course course, CourseReservation reservation) {
        this.course = course;
        this.reservation = reservation;
        this.schoolName = reservation != null ? reservation.getSchool() : null;
    }
}
