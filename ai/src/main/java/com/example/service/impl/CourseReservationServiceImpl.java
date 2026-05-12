package com.example.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.entity.CourseReservation;
import com.example.service.CourseReservationService;
import com.example.mapper.CourseReservationMapper;
import org.springframework.stereotype.Service;

/**
* @author 浩
* @description 针对表【course_reservation】的数据库操作Service实现
* @createDate 2026-05-09 14:50:18
*/
@Service
public class CourseReservationServiceImpl extends ServiceImpl<CourseReservationMapper, CourseReservation>
    implements CourseReservationService{

    @Override
    public Integer createCourseReservation(String course, String school, String studentName, String contactInfo, String remark) {
        CourseReservation reservation = new CourseReservation();
        reservation.setCourse(course);
        reservation.setSchool(school);
        reservation.setStudentName(studentName);
        reservation.setContactInfo(contactInfo);
        reservation.setRemark(remark);
        
        // 保存到数据库
        this.save(reservation);
        
        // 返回新创建的预约记录ID
        return reservation.getId();
    }
}



