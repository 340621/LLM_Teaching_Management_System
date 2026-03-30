<script setup>
import { ref, onMounted, computed } from 'vue'
import { useRoute } from 'vue-router'
import { getCourseById } from '@/api/course'
import { analyzeCourse } from '@/api/ai'
import { ElMessage } from 'element-plus'
import { Flag, Message, Promotion, Check, Tickets } from '@element-plus/icons-vue'

const route = useRoute()
const courseId = computed(() => route.query.courseId)
const courseName = computed(() => route.query.courseName)

const course = ref(null)
const loading = ref(false)

// AI分析数据（由后端提供）
const aiAnalysis = ref({
  prerequisites: [],
  extensionCourses: [],
  studyAdvice: '',
  tags: []
})

// 格式化学习建议，将每个要点换行显示
const formatAdvice = (advice) => {
  if (!advice) return []
  
  // 按数字序号分割
  const items = advice.split(/\d+\./).filter(item => item.trim())
  return items.map((item, index) => `${index + 1}. ${item.trim()}`)
}

const fetchCourse = async () => {
  if (!courseId.value) return
  
  loading.value = true
  try {
    const res = await getCourseById(courseId.value)
    if (res.code === 1) {
      course.value = res.data
      // 调用大模型API获取分析数据
      try {
            console.log('Calling analyzeCourse with course name:', course.value.name)
            const analysisRes = await analyzeCourse(course.value.name)
            console.log('Analysis response:', analysisRes)
            if (analysisRes.code === 1) {
              // 检查返回的数据是否是字符串，如果是则解析为 JSON
              if (typeof analysisRes.data === 'string') {
                try {
                  aiAnalysis.value = JSON.parse(analysisRes.data)
                  console.log('Parsed analysis data:', aiAnalysis.value)
                } catch (parseError) {
                  console.error('Error parsing analysis data:', parseError)
                  ElMessage.warning('解析AI分析数据失败，使用默认数据')
                  // 设置默认空数据
                  aiAnalysis.value = {
                    prerequisites: [],
                    extensionCourses: [],
                    studyAdvice: '暂无学习建议',
                    tags: []
                  }
                }
              } else {
                aiAnalysis.value = analysisRes.data
                console.log('Analysis data:', aiAnalysis.value)
              }
            } else {
              console.error('Analysis API error:', analysisRes.msg)
              ElMessage.warning('获取AI分析数据失败，使用默认数据')
              // 设置默认空数据
              aiAnalysis.value = {
                prerequisites: [],
                extensionCourses: [],
                studyAdvice: '暂无学习建议',
                tags: []
              }
            }
          } catch (analysisError) {
            console.error('Error fetching AI analysis:', analysisError)
            ElMessage.warning('获取AI分析数据失败，使用默认数据')
            // 设置默认空数据
            aiAnalysis.value = {
              prerequisites: [],
              extensionCourses: [],
              studyAdvice: '暂无学习建议',
              tags: []
            }
          }
    } else {
      ElMessage.error(res.msg || '获取课程信息失败')
    }
  } catch (error) {
    console.error('Error fetching course:', error)
    ElMessage.error('获取课程信息失败')
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  fetchCourse()
})
</script>

<template>
  <div class="course-analysis-container">
    <div class="analysis-header">
      <h2>
        <span class="ai-icon">AI</span>
        🤖课程智能分析报告
      </h2>
    </div>
    
    <div class="analysis-content" v-loading="loading" element-loading-text="正在分析中...">
      <!-- 课程基本信息 -->
      <div class="section">
        <h3 class="section-title blue-title">
          📌课程名称：{{ courseName || course?.name || '暂无数据' }}
        </h3>
      </div>
      
      <!-- AI智能分析 - 先修课程 -->
      <div class="section">
        <h3 class="section-title blue-title">
          📚AI智能分析 - 先修课程
        </h3>
        <ul v-if="!loading && aiAnalysis.prerequisites && aiAnalysis.prerequisites.length > 0" class="list-item">
          <li v-for="(item, index) in aiAnalysis.prerequisites" :key="index">
            {{ item.name }}
            <span v-if="item.level" class="level-tag">({{ item.level }})</span>
          </li>
        </ul>
        <p v-else-if="!loading" class="no-data">暂无数据</p>
      </div>
      
      <!-- AI推荐 - 外延拓展课程 -->
      <div class="section">
        <h3 class="section-title blue-title">
          🚀AI推荐 - 外延拓展课程
        </h3>
        <ul v-if="!loading && aiAnalysis.extensionCourses && aiAnalysis.extensionCourses.length > 0" class="list-item">
          <li v-for="(item, index) in aiAnalysis.extensionCourses" :key="index">
            {{ item }}
          </li>
        </ul>
        <p v-else-if="!loading" class="no-data">暂无数据</p>
      </div>
      
      <!-- 学习建议 -->
      <div class="section">
        <h3 class="section-title blue-title">
          💡学习建议
        </h3>
        <div v-if="!loading" class="advice-text">
          <div v-if="aiAnalysis.studyAdvice" class="advice-list">
            <div v-for="(item, index) in formatAdvice(aiAnalysis.studyAdvice)" :key="index" class="advice-item">
              {{ item }}
            </div>
          </div>
          <p v-else>暂无数据</p>
        </div>
      </div>
      
      <!-- 相关标签 -->
      <div class="section">
        <h3 class="section-title blue-title">
          🏷相关标签
        </h3>
        <div v-if="!loading && aiAnalysis.tags && aiAnalysis.tags.length > 0" class="tags-container">
          <el-tag v-for="(tag, index) in aiAnalysis.tags" :key="index" size="small" effect="plain" class="tag-item">
            {{ tag }}
          </el-tag>
        </div>
        <p v-else-if="!loading" class="no-data">暂无数据</p>
      </div>
    </div>
  </div>
</template>

<style scoped>
.course-analysis-container {
  padding: 20px;
  font-family: 'Microsoft YaHei', Arial, sans-serif;
  max-width: 800px;
  margin: 0 auto;
}

.analysis-header {
  margin-bottom: 20px;
  display: flex;
  align-items: center;
}

.analysis-header h2 {
  margin: 0;
  font-size: 20px;
  color: #333;
  display: flex;
  align-items: center;
  font-weight: 600;
}

.ai-icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 28px;
  height: 28px;
  background-color: #1890ff;
  border-radius: 50%;
  margin-right: 10px;
  color: white;
  font-weight: bold;
  font-size: 16px;
}

.analysis-content {
  background-color: #ffffff;
  border-radius: 8px;
  padding: 20px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
}

.section {
  margin-bottom: 24px;
}

.section:last-child {
  margin-bottom: 0;
}

.section-title {
  font-size: 16px;
  font-weight: 600;
  margin-bottom: 12px;
  display: flex;
  align-items: center;
}

/* 蓝色标题 */
.blue-title {
  color: #1890ff;
}

.blue-title .title-icon {
  color: #1890ff;
  margin-right: 8px;
}

.info-item {
  margin-bottom: 8px;
  line-height: 1.5;
}

.info-label {
  font-weight: 500;
  color: #666;
  margin-right: 10px;
}

.info-value {
  color: #333;
  font-weight: 400;
}

.list-item {
  padding-left: 20px;
  margin: 0;
  list-style-type: disc;
  text-align: left;
}

.list-item li {
  margin-bottom: 8px;
  line-height: 1.5;
  color: #333;
  text-align: left;
}

.level-tag {
  color: #1890ff;
  font-size: 14px;
  font-weight: 500;
  margin-left: 8px;
}

.advice-text {
  line-height: 1.6;
  color: #333;
  margin: 0;
  padding: 0;
  text-align: left;
}

.advice-list {
  margin: 0;
  padding: 0;
}

.advice-item {
  margin-bottom: 12px;
  line-height: 1.6;
  color: #333;
  text-align: left;
}

.tags-container {
  margin-top: 8px;
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.tag-item {
  margin: 0;
  background-color: #f0f0f0;
  color: #666;
  border: 1px solid #e0e0e0;
  border-radius: 4px;
  padding: 2px 8px;
  font-size: 12px;
}

.no-data {
  color: #999;
  font-style: italic;
  padding-left: 20px;
  margin: 0;
  line-height: 1.6;
}

/* 响应式设计 */
@media (max-width: 768px) {
  .course-analysis-container {
    padding: 16px;
    max-width: 100%;
  }
  
  .analysis-header h2 {
    font-size: 18px;
  }
  
  .ai-icon {
    width: 24px;
    height: 24px;
    font-size: 14px;
  }
  
  .analysis-content {
    padding: 16px;
  }
}
</style>