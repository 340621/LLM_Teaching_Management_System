package com.itjay.service;

import com.itjay.pojo.CourseMaterial;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

public interface CourseMaterialService {
    /**
     * 上传课程资料
     * @param file 上传的文件
     * @param courseId 课程ID
     * @param name 资料名称
     * @param type 资料类型
     * @param uploaderId 上传者ID
     * @return 课程资料
     */
    CourseMaterial uploadMaterial(MultipartFile file, String courseId, String name, String type, String uploaderId) throws IOException;

    /**
     * 根据课程ID获取课程资料列表
     * @param courseId 课程ID
     * @return 课程资料列表
     */
    List<CourseMaterial> getMaterialsByCourseId(String courseId);

    /**
     * 根据ID获取课程资料
     * @param id 课程资料ID
     * @return 课程资料
     */
    CourseMaterial getMaterialById(Integer id);

    /**
     * 删除课程资料
     * @param id 课程资料ID
     * @return 是否删除成功
     */
    boolean deleteMaterial(Integer id);
}
