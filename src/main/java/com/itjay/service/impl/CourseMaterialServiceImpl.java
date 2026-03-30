package com.itjay.service.impl;

import com.itjay.mapper.CourseMaterialMapper;
import com.itjay.pojo.CourseMaterial;
import com.itjay.service.CourseMaterialService;
import com.itjay.service.FileService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Date;
import java.util.List;

@Service
public class CourseMaterialServiceImpl implements CourseMaterialService {

    @Autowired
    private CourseMaterialMapper courseMaterialMapper;

    @Autowired
    private FileService fileService;

    @Override
    public CourseMaterial uploadMaterial(MultipartFile file, String courseId, String name, String type, String uploaderId) throws IOException {
        // 上传文件
        String filePath = fileService.uploadFile(file, courseId, file.getOriginalFilename());

        // 创建课程资料对象
        CourseMaterial material = new CourseMaterial();
        material.setCourseId(courseId);
        material.setName(name);
        material.setType(type);
        material.setFilePath(filePath);
        material.setUploadTime(new Date());
        material.setUploaderId(uploaderId);

        // 保存到数据库
        courseMaterialMapper.insert(material);

        return material;
    }

    @Override
    public List<CourseMaterial> getMaterialsByCourseId(String courseId) {
        return courseMaterialMapper.getByCourseId(courseId);
    }

    @Override
    public CourseMaterial getMaterialById(Integer id) {
        return courseMaterialMapper.getById(id);
    }

    @Override
    public boolean deleteMaterial(Integer id) {
        // 获取课程资料
        CourseMaterial material = courseMaterialMapper.getById(id);
        if (material == null) {
            return false;
        }

        // 删除文件
        fileService.deleteFile(material.getFilePath());

        // 删除数据库记录
        int result = courseMaterialMapper.delete(id);
        return result > 0;
    }
}
