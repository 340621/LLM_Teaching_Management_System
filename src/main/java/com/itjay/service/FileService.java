package com.itjay.service;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;

@Service
public class FileService {

    // 存储文件的根目录
    private static final String UPLOAD_DIR = "uploads";

    public FileService() {
        // 确保上传目录存在
        File uploadDir = new File(UPLOAD_DIR);
        if (!uploadDir.exists()) {
            uploadDir.mkdirs();
        }
    }

    /**
     * 上传文件
     * @param file 上传的文件
     * @param courseId 课程ID
     * @param fileName 文件名
     * @return 存储的文件路径
     */
    public String uploadFile(MultipartFile file, String courseId, String fileName) throws IOException {
        // 创建课程目录
        String courseDir = UPLOAD_DIR + File.separator + courseId;
        File courseDirectory = new File(courseDir);
        if (!courseDirectory.exists()) {
            courseDirectory.mkdirs();
        }

        // 生成唯一文件名
        String uniqueFileName = UUID.randomUUID().toString() + "_" + fileName;
        String filePath = courseDir + File.separator + uniqueFileName;

        // 保存文件
        Path path = Paths.get(filePath);
        Files.write(path, file.getBytes());

        return filePath;
    }

    /**
     * 获取文件
     * @param filePath 文件路径
     * @return 文件
     */
    public File getFile(String filePath) {
        return new File(filePath);
    }

    /**
     * 删除文件
     * @param filePath 文件路径
     * @return 是否删除成功
     */
    public boolean deleteFile(String filePath) {
        File file = new File(filePath);
        return file.exists() && file.delete();
    }
}
