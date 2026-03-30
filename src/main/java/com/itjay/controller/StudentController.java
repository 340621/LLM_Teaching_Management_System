package com.itjay.controller;
import com.itjay.pojo.Result;
import com.itjay.pojo.Student;
import com.itjay.service.StudentService;
import com.itjay.service.CourseMaterialService;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;

@RestController
@RequestMapping("/api/students")
@CrossOrigin
public class StudentController {

    @Autowired
    private StudentService studentService;

    @Autowired
    private CourseMaterialService courseMaterialService;

    @GetMapping("/{id}")
    public Result getById(@PathVariable("id") String studentId) {
        Student student = studentService.getById(studentId);
        if (student != null) {
            return Result.success(student);
        } else {
            return Result.error("学生不存在");
        }
    }

    @GetMapping
    public Result getAll() {
        return Result.success(studentService.getAll());
    }

    @PostMapping("/search")
    public Result search(@RequestBody Student student) {
        return Result.success(studentService.getByCondition(student));
    }

    @PostMapping
    public Result add(@RequestBody Student student) {
        if (studentService.getById(student.getStudentId()) != null) {
            return Result.error("学号已存在");
        }
        return Result.success(studentService.add(student));
    }

    @PutMapping
    public Result update(@RequestBody Student student) {
        return Result.success(studentService.update(student));
    }

    @DeleteMapping("/{id}")
    public Result delete(@PathVariable("id") String studentId) {
        return Result.success(studentService.delete(studentId));
    }

    @PostMapping("/login")
    public Result login(@RequestBody Student student) {
        Student result = studentService.login(student.getStudentId(), student.getPassword());
        if (result != null) {
            return Result.success(result);
        } else {
            return Result.error("学号或密码错误");
        }
    }

    // 获取课程资料列表
    @GetMapping("/courses/{courseId}/materials")
    public Result getCourseMaterials(@PathVariable("courseId") String courseId) {
        return Result.success(courseMaterialService.getMaterialsByCourseId(courseId));
    }

    // 下载课程资料
    @GetMapping("/materials/{id}/download")
    public void downloadMaterial(@PathVariable("id") Integer id, HttpServletResponse response) {
        com.itjay.pojo.CourseMaterial material = courseMaterialService.getMaterialById(id);
        if (material == null) {
            try {
                response.getWriter().write("课程资料不存在");
            } catch (IOException e) {
                e.printStackTrace();
            }
            return;
        }

        File file = new File(material.getFilePath());
        if (!file.exists()) {
            try {
                response.getWriter().write("文件不存在");
            } catch (IOException e) {
                e.printStackTrace();
            }
            return;
        }

        // 获取文件的 MIME 类型
        String contentType = getContentType(file.getName());
        response.setContentType(contentType);
        try {
            response.setHeader("Content-Disposition", "attachment; filename=" + URLEncoder.encode(material.getName(), StandardCharsets.UTF_8));
        } catch (Exception e) {
            e.printStackTrace();
        }

        try (FileInputStream fis = new FileInputStream(file);
             OutputStream os = response.getOutputStream()) {
            byte[] buffer = new byte[1024];
            int len;
            while ((len = fis.read(buffer)) != -1) {
                os.write(buffer, 0, len);
            }
            os.flush();
        } catch (IOException e) {
            e.printStackTrace();
            try {
                response.getWriter().write("下载失败");
            } catch (IOException ex) {
                ex.printStackTrace();
            }
        }
    }

    // 获取文件的 MIME 类型
    private String getContentType(String fileName) {
        String contentType = "application/octet-stream";
        String extension = fileName.substring(fileName.lastIndexOf('.') + 1).toLowerCase();
        switch (extension) {
            case "pdf":
                contentType = "application/pdf";
                break;
            case "doc":
                contentType = "application/msword";
                break;
            case "docx":
                contentType = "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
                break;
            case "ppt":
                contentType = "application/vnd.ms-powerpoint";
                break;
            case "pptx":
                contentType = "application/vnd.openxmlformats-officedocument.presentationml.presentation";
                break;
            case "xls":
                contentType = "application/vnd.ms-excel";
                break;
            case "xlsx":
                contentType = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
                break;
            case "txt":
                contentType = "text/plain";
                break;
            case "jpg":
            case "jpeg":
                contentType = "image/jpeg";
                break;
            case "png":
                contentType = "image/png";
                break;
            case "gif":
                contentType = "image/gif";
                break;
        }
        return contentType;
    }
} 