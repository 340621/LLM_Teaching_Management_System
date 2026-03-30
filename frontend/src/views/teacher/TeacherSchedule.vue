<template>
  <div class="teacher-schedule-page">
    <el-card class="schedule-card">
      <template #header>
        <div class="card-header">
          <h2>我的课表</h2>
          <el-select v-model="selectedSemester" @change="fetchSchedule" placeholder="选择学期">
            <el-option value="2023-2024-1" label="2023-2024 第一学期" />
            <el-option value="2023-2024-2" label="2023-2024 第二学期" />
            <el-option value="2024-2025-1" label="2024-2025 第一学期" />
            <el-option value="2024-2025-2" label="2024-2025 第二学期" />
            <el-option value="2025-2026-1" label="2025-2026 第一学期" />
            <el-option value="2025-2026-2" label="2025-2026 第二学期" />
          </el-select>
        </div>
      </template>
      
      <div class="schedule-container">
        <div class="schedule-grid">
          <div class="grid-header">
            <div class="time-slot"></div>
            <div 
              v-for="day in days" 
              :key="day.value" 
              class="day-header"
            >
              {{ day.label }}
            </div>
          </div>
          
          <div 
            v-for="slot in timeSlots" 
            :key="slot.value"
            class="time-row"
          >
            <div class="time-slot">
              {{ slot.label }}
            </div>
            <div 
              v-for="day in days" 
              :key="day.value"
              class="course-cell"
            >
              <div 
                v-for="course in getCoursesForSlot(day.value, slot.value)" 
                :key="course.courseId"
                class="course-item"
                :class="{ 'has-conflict': hasConflict(day.value, slot.value) }"
                @click="showCourseDetail(course)"
              >
                <div class="course-name">{{ course.name }}</div>
                <div class="course-location">{{ course.classLocation || '无地点' }}</div>
              </div>
            </div>
          </div>
        </div>
      </div>
    </el-card>
    
    <!-- 课程详情对话框 -->
    <el-dialog
      v-model="detailDialogVisible"
      title="课程详情"
      width="600px"
    >
      <div v-if="currentCourse" class="course-detail">
        <el-descriptions :column="2" border>
          <el-descriptions-item label="课程编号">{{ currentCourse.courseId }}</el-descriptions-item>
          <el-descriptions-item label="课程名称">{{ currentCourse.name }}</el-descriptions-item>
          <el-descriptions-item label="学分">{{ currentCourse.credit }}</el-descriptions-item>
          <el-descriptions-item label="学时">{{ currentCourse.hours }}</el-descriptions-item>
          <el-descriptions-item label="学期">{{ currentCourse.semester }}</el-descriptions-item>
          <el-descriptions-item label="上课时间">{{ currentCourse.classTime }}</el-descriptions-item>
          <el-descriptions-item label="上课地点">{{ currentCourse.classLocation }}</el-descriptions-item>
          <el-descriptions-item label="已选人数">{{ currentCourse.currentStudents }}/{{ currentCourse.maxStudents }}</el-descriptions-item>
          <el-descriptions-item label="课程描述" :span="2">{{ currentCourse.description }}</el-descriptions-item>
        </el-descriptions>
      </div>
      <template #footer>
        <el-button @click="detailDialogVisible = false">关闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted, computed } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getTeacherCourses, getCourseById } from '@/api/teacher'
import { useUserStore } from '@/stores/user'

const router = useRouter()
const userStore = useUserStore()

const selectedSemester = ref('2023-2024-1')
const courses = ref([])
const loading = ref(false)

const days = [
  { value: '1', label: '周一' },
  { value: '2', label: '周二' },
  { value: '3', label: '周三' },
  { value: '4', label: '周四' },
  { value: '5', label: '周五' },
  { value: '6', label: '周六' },
  { value: '7', label: '周日' }
]

const timeSlots = [
  { value: '1', label: '第1-2节' },
  { value: '2', label: '第3-4节' },
  { value: '3', label: '第5-6节' },
  { value: '4', label: '第7-8节' },
  { value: '5', label: '第9-10节' }
]

const detailDialogVisible = ref(false)
const currentCourse = ref(null)

const fetchSchedule = async () => {
  try {
    loading.value = true
    const res = await getTeacherCourses()
    if (res.code === 1) {
      // 筛选当前学期的课程
      courses.value = res.data.filter(course => course.semester === selectedSemester.value)
    } else {
      ElMessage.error(res.msg || '获取课程失败')
      courses.value = []
    }
  } catch (error) {
    console.error('Error fetching courses:', error)
    ElMessage.error('获取课程失败')
    courses.value = []
  } finally {
    loading.value = false
  }
}

const getCoursesForSlot = (day, slot) => {
  return courses.value.filter(course => {
    if (!course.classTime) return false
    // 解析上课时间，假设格式为 "第1-2节 (周一)"
    const timeRegex = new RegExp(`第${slot}-.*节.*\(${days.find(d => d.value === day).label}\)`)
    return timeRegex.test(course.classTime)
  })
}

const hasConflict = (day, slot) => {
  const slotCourses = getCoursesForSlot(day, slot)
  return slotCourses.length > 1
}

const showCourseDetail = async (course) => {
  try {
    const res = await getCourseById(course.courseId)
    if (res.code === 1) {
      currentCourse.value = res.data
      detailDialogVisible.value = true
    } else {
      ElMessage.error(res.msg || '获取课程详情失败')
    }
  } catch (error) {
    console.error('Error fetching course detail:', error)
    ElMessage.error('获取课程详情失败')
  }
}

onMounted(() => {
  fetchSchedule()
})
</script>

<style scoped>
.teacher-schedule-page {
  padding: 20px;
  background-color: #f5f7fa;
  min-height: 100vh;
}

.schedule-card {
  margin-bottom: 20px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.card-header h2 {
  margin: 0;
  font-size: 18px;
  font-weight: bold;
}

.schedule-container {
  margin-top: 20px;
}

.schedule-grid {
  display: grid;
  grid-template-columns: 80px repeat(7, 1fr);
  gap: 1px;
  background-color: #e0e0e0;
  border: 1px solid #e0e0e0;
}

.grid-header {
  display: contents;
}

.day-header {
  background-color: #f0f0f0;
  padding: 10px;
  text-align: center;
  font-weight: bold;
  border: 1px solid #e0e0e0;
}

.time-row {
  display: contents;
}

.time-slot {
  background-color: #f0f0f0;
  padding: 10px;
  text-align: center;
  font-weight: bold;
  border: 1px solid #e0e0e0;
  height: 100px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.course-cell {
  background-color: white;
  border: 1px solid #e0e0e0;
  height: 100px;
  padding: 5px;
  position: relative;
}

.course-item {
  background-color: #e6f7ff;
  border-radius: 4px;
  padding: 5px;
  margin-bottom: 5px;
  cursor: pointer;
  transition: all 0.3s ease;
  border: 1px solid #91d5ff;
}

.course-item:hover {
  background-color: #bae7ff;
  transform: translateY(-2px);
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.1);
}

.course-item.has-conflict {
  background-color: #fff2f0;
  border-color: #ff7875;
}

.course-item.has-conflict:hover {
  background-color: #ffccc7;
}

.course-name {
  font-size: 12px;
  font-weight: bold;
  margin-bottom: 3px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.course-location {
  font-size: 10px;
  color: #666;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.course-detail {
  margin-top: 20px;
}
</style>