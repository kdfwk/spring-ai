package com.example.mapper;

import com.example.entity.School;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

/**
* @author 浩
* @description 针对表【school(校区表)】的数据库操作Mapper
* @createDate 2026-05-09 14:50:18
* @Entity com.example.entity.School
*/
@Mapper
public interface SchoolMapper extends BaseMapper<School> {

}



