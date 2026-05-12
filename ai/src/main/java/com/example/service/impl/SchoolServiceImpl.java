package com.example.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.entity.School;
import com.example.service.SchoolService;
import com.example.mapper.SchoolMapper;
import org.springframework.stereotype.Service;

/**
* @author 浩
* @description 针对表【school(校区表)】的数据库操作Service实现
* @createDate 2026-05-09 14:50:18
*/
@Service
public class SchoolServiceImpl extends ServiceImpl<SchoolMapper, School>
    implements SchoolService{

}



