package com.example.mapper;

import com.example.entity.CourseReservation;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

/**
* @author 浩
* @description 针对表【course_reservation】的数据库操作Mapper
* @createDate 2026-05-09 14:50:18
* @Entity com.example.entity.CourseReservation
*/
@Mapper
public interface CourseReservationMapper extends BaseMapper<CourseReservation> {

}



