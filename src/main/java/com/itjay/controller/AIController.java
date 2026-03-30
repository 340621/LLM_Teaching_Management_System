package com.itjay.controller;

import com.itjay.pojo.Result;
import org.springframework.web.bind.annotation.*;
import org.json.JSONObject;
import org.json.JSONArray;

import java.util.ArrayList;
import java.util.List;
import java.io.*;
import java.net.*;

@RestController
@RequestMapping("/api/ai")
@CrossOrigin
public class AIController {

    // 调用大模型 API 进行课程分析
    @PostMapping("/analyze-course")
    public Result analyzeCourse(@RequestBody CourseAnalysisRequest request) {
        String courseName = request.getCourseName();
        
        try {
            // 调用千问大模型 API
            CourseAnalysisResult result = generateAIAnalysis(courseName);
            return Result.success(result);
        } catch (Exception e) {
            e.printStackTrace();
            return Result.error("分析失败: " + e.getMessage());
        }
    }

    // 调用大模型 API 进行课程分析
    private CourseAnalysisResult generateAIAnalysis(String courseName) throws Exception {
        CourseAnalysisResult result = new CourseAnalysisResult();



//        // 千问 API 调用示例
//        // 请替换为您的千问 API 密钥和 endpoint
//        String apiKey = "sk-08d02520479e479a8b6016e5cfe8387c"; // 在这里填入您的千问 API 密钥
//        String endpoint = "https://dashscope.aliyuncs.com/compatible-mode/v1"; // 千问 API endpoint
//
//        // 构建请求参数
//        String requestBody = "{" +
//            "\"model\": \"qwen1.5-110b-chat\"," +
//            "\"messages\": [" +
//            "{" +
//            "\"role\": \"system\"," +
//            "\"content\": \"你是一个课程分析助手，需要对课程进行智能分析，包括先修课程、外延拓展课程、学习建议和相关标签。\"" +
//            "}," +
//            "{" +
//            "\"role\": \"user\"," +
//            "\"content\": \"请分析课程：'" + courseName + "'，包括：1. 先修课程（包括重要程度）；2. 外延拓展课程；3. 学习建议；4. 相关标签。请按照 JSON 格式返回，字段名分别为 prerequisites（数组，每个元素包含 name 和 level）、extensionCourses（数组）、studyAdvice（字符串）、tags（数组）。\"" +
//            "}" +
//            "]," +
//            "\"temperature\": 0.7" +
//            "}";



         // deepseek API 调用示例
         // deepseek API 密钥和 endpoint
         String apiKey = "sk-943f5070ba7344d8a5dd73aa9d561b25"; // deepseek API 密钥
         String endpoint = "https://api.deepseek.com/chat/completions"; // deepseek API endpoint
         //  API endpoint
        
         // 构建请求参数
         String requestBody = "{" +
             "\"model\": \"deepseek-chat\"," +
             "\"messages\": [" +
             "{" +
             "\"role\": \"system\"," +
             "\"content\": \"你是一个课程分析助手，需要对课程进行智能分析，包括先修课程、外延拓展课程、学习建议和相关标签。\"" +
             "}," +
             "{" +
             "\"role\": \"user\"," +
             "\"content\": \"请分析课程：'" + courseName + "'，包括：1. 先修课程（包括重要程度）；2. 外延拓展课程；3. 学习建议；4. 相关标签。请按照 JSON 格式返回，字段名分别为 prerequisites（数组，每个元素包含 name 和 level）、extensionCourses（数组）、studyAdvice（字符串）、tags（数组）。\"" +
             "}" +
             "]," +
             "\"temperature\": 0.7" +
             "}";
        
        // 创建 HTTP 请求
        HttpURLConnection conn = (HttpURLConnection) new URL(endpoint).openConnection();
        conn.setRequestMethod("POST");
        conn.setRequestProperty("Content-Type", "application/json");
        conn.setRequestProperty("Authorization", "Bearer " + apiKey);
        conn.setDoOutput(true);
        
        // 发送请求
        try (OutputStream os = conn.getOutputStream()) {
            byte[] input = requestBody.getBytes("utf-8");
            os.write(input, 0, input.length);
        }
        
        // 检查响应状态码
        int responseCode = conn.getResponseCode();
        if (responseCode != HttpURLConnection.HTTP_OK) {
            // 读取错误响应
            String errorMessage = "Server returned HTTP response code: " + responseCode + " for URL: " + endpoint;
            try {
                InputStream errorStream = conn.getErrorStream();
                if (errorStream != null) {
                    try (BufferedReader br = new BufferedReader(
                            new InputStreamReader(errorStream, "utf-8"))) {
                        StringBuilder errorResponse = new StringBuilder();
                        String errorLine = null;
                        while ((errorLine = br.readLine()) != null) {
                            errorResponse.append(errorLine.trim());
                        }
                        errorMessage += "\nError: " + errorResponse.toString();
                    }
                }
            } catch (Exception e) {
                // 忽略错误处理中的异常
            }
            throw new Exception(errorMessage);
        }
        
        // 读取响应
        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(conn.getInputStream(), "utf-8"))) {
            StringBuilder response = new StringBuilder();
            String responseLine = null;
            while ((responseLine = br.readLine()) != null) {
                response.append(responseLine.trim());
            }
            
            // 解析响应
            String responseStr = response.toString().trim();
            if (!responseStr.startsWith("{")) {
                throw new Exception("Invalid JSON response from API: " + responseStr);
            }
            JSONObject jsonResponse = new JSONObject(responseStr);
            String content = jsonResponse.getJSONArray("choices").getJSONObject(0).getJSONObject("message").getString("content");
            
            // 解析返回的 JSON 内容
            String contentStr = content.trim();
            // 移除 Markdown 代码块标记
            if (contentStr.startsWith("```json")) {
                contentStr = contentStr.substring(7); // 移除 "```json"
                int endIndex = contentStr.lastIndexOf("```");
                if (endIndex != -1) {
                    contentStr = contentStr.substring(0, endIndex).trim();
                }
            } else if (contentStr.startsWith("```")) {
                contentStr = contentStr.substring(3); // 移除 "```"
                int endIndex = contentStr.lastIndexOf("```");
                if (endIndex != -1) {
                    contentStr = contentStr.substring(0, endIndex).trim();
                }
            }
            // 检查是否是有效的 JSON
            if (!contentStr.startsWith("{")) {
                throw new Exception("Invalid JSON content from API: " + contentStr);
            }
            JSONObject analysisJson = new JSONObject(contentStr);
            
            // 解析先修课程
            if (analysisJson.has("prerequisites")) {
                JSONArray prerequisitesArray = analysisJson.getJSONArray("prerequisites");
                List<Prerequisite> prerequisites = new ArrayList<>();
                for (int i = 0; i < prerequisitesArray.length(); i++) {
                    JSONObject obj = prerequisitesArray.getJSONObject(i);
                    prerequisites.add(new Prerequisite(obj.getString("name"), obj.getString("level")));
                }
                result.setPrerequisites(prerequisites);
            }
            
            // 解析外延拓展课程
            if (analysisJson.has("extensionCourses")) {
                JSONArray extensionCoursesArray = analysisJson.getJSONArray("extensionCourses");
                List<String> extensionCourses = new ArrayList<>();
                for (int i = 0; i < extensionCoursesArray.length(); i++) {
                    extensionCourses.add(extensionCoursesArray.getString(i));
                }
                result.setExtensionCourses(extensionCourses);
            }
            
            // 解析学习建议
            if (analysisJson.has("studyAdvice")) {
                result.setStudyAdvice(analysisJson.getString("studyAdvice"));
            }
            
            // 解析相关标签
            if (analysisJson.has("tags")) {
                JSONArray tagsArray = analysisJson.getJSONArray("tags");
                List<String> tags = new ArrayList<>();
                for (int i = 0; i < tagsArray.length(); i++) {
                    tags.add(tagsArray.getString(i));
                }
                result.setTags(tags);
            }
        }
        
        return result;
    }

    // 课程分析请求类
    static class CourseAnalysisRequest {
        private String courseName;

        public String getCourseName() {
            return courseName;
        }

        public void setCourseName(String courseName) {
            this.courseName = courseName;
        }
    }

    // 课程分析结果类
    static class CourseAnalysisResult {
        private List<Prerequisite> prerequisites;
        private List<String> extensionCourses;
        private String studyAdvice;
        private List<String> tags;

        public List<Prerequisite> getPrerequisites() {
            return prerequisites;
        }

        public void setPrerequisites(List<Prerequisite> prerequisites) {
            this.prerequisites = prerequisites;
        }

        public List<String> getExtensionCourses() {
            return extensionCourses;
        }

        public void setExtensionCourses(List<String> extensionCourses) {
            this.extensionCourses = extensionCourses;
        }

        public String getStudyAdvice() {
            return studyAdvice;
        }

        public void setStudyAdvice(String studyAdvice) {
            this.studyAdvice = studyAdvice;
        }

        public List<String> getTags() {
            return tags;
        }

        public void setTags(List<String> tags) {
            this.tags = tags;
        }
    }

    // 先修课程类
    static class Prerequisite {
        private String name;
        private String level;

        public Prerequisite(String name, String level) {
            this.name = name;
            this.level = level;
        }

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public String getLevel() {
            return level;
        }

        public void setLevel(String level) {
            this.level = level;
        }
    }
}
