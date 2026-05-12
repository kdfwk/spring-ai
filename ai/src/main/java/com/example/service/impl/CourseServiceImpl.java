package com.example.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.entity.Course;
import com.example.service.CourseService;
import com.example.mapper.CourseMapper;
import org.springframework.stereotype.Service;

/**
* @author 浩
* @description 针对表【course(学科表)】的数据库操作Service实现
* @createDate 2026-05-09 14:50:18
*/
@Service
public class CourseServiceImpl extends ServiceImpl<CourseMapper, Course>
    implements CourseService{

}



