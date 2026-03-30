package com.itjay.mapper;

import com.itjay.pojo.CourseMaterial;
import java.util.List;

public interface CourseMaterialMapper {
    /**
     * 插入课程资料
     * @param material 课程资料
     * @return 影响的行数
     */
    int insert(CourseMaterial material);

    /**
     * 根据课程ID获取课程资料列表
     * @param courseId 课程ID
     * @return 课程资料列表
     */
    List<CourseMaterial> getByCourseId(String courseId);

    /**
     * 根据ID获取课程资料
     * @param id 课程资料ID
     * @return 课程资料
     */
    CourseMaterial getById(Integer id);

    /**
     * 删除课程资料
     * @param id 课程资料ID
     * @return 影响的行数
     */
    int delete(Integer id);

    /**
     * 根据课程ID删除所有课程资料
     * @param courseId 课程ID
     * @return 影响的行数
     */
    int deleteByCourseId(String courseId);
}
