package com.example.service;

import com.example.entity.CourseReservation;
import com.baomidou.mybatisplus.extension.service.IService;

/**
* @author 浩
* @description 针对表【course_reservation】的数据库操作Service
* @createDate 2026-05-09 14:50:18
*/
public interface CourseReservationService extends IService<CourseReservation> {
    /**
     * 创建课程预约记录
     * @param course 课程名称
     * @param school 校区
     * @param studentName 学生姓名
     * @param contactInfo 联系方式
     * @param remark 备注
     * @return 返回预约记录的ID
     */
    Integer createCourseReservation(String course, String school, String studentName, String contactInfo, String remark);
}
