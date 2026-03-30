<script setup>
import { ref, onMounted, computed } from 'vue'
import { getAllCourses } from '@/api/course'
import { ElMessage } from 'element-plus'

const courses = ref([])
const loading = ref(false)
const currentSemester = ref('2023-2024-1') // 当前学期，实际项目中可以从系统配置或用户选择获取

const fetchCourses = async () => {
  loading.value = true
  try {
    const res = await getAllCourses()
    if (res.code === 1) {
      // 只显示本学期的课程
      courses.value = (res.data || []).filter(course => course.semester === currentSemester.value)
    } else {
      ElMessage.error(res.msg || '获取课程列表失败')
    }
  } catch (error) {
    console.error('Error fetching courses:', error)
    ElMessage.error('获取课程列表失败')
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  fetchCourses()
})

// 按周几和时间段整理课程
const schedule = computed(() => {
  // 定义时间段
  const timeSlots = [
    { id: 1, name: '第1-2节' },
    { id: 2, name: '第3-4节' },
    { id: 3, name: '第5-6节' },
    { id: 4, name: '第7-8节' },
    { id: 5, name: '第9-10节' }
  ]
  
  // 定义星期
  const weekdays = [
    { id: 1, name: '周一' },
    { id: 2, name: '周二' },
    { id: 3, name: '周三' },
    { id: 4, name: '周四' },
    { id: 5, name: '周五' },
    { id: 6, name: '周六' },
    { id: 7, name: '周日' }
  ]
  
  // 初始化课表
  const result = timeSlots.map(timeSlot => {
    const dayCourses = weekdays.map(weekday => {
      // 查找对应时间段和星期的课程
      const course = courses.value.find(c => {
        // 匹配格式："第1,3,5,7周 周一 1-2节"
        const classTimeMatch = c.classTime && c.classTime.match(/第.*周\s*(周一|周二|周三|周四|周五|周六|周日)\s*(\d+)-(\d+)节/)
        if (!classTimeMatch) {
          // 兼容旧格式："周一 1-2节"
          const oldFormatMatch = c.classTime && c.classTime.match(/(周一|周二|周三|周四|周五|周六|周日)\s*(\d+)-(\d+)节/)
          if (!oldFormatMatch) return false
          const dayName = oldFormatMatch[1]
          const startSection = parseInt(oldFormatMatch[2])
          const endSection = parseInt(oldFormatMatch[3])
          return dayName === weekday.name && startSection === (timeSlot.id * 2 - 1)
        }
        
        const dayName = classTimeMatch[1]
        const startSection = parseInt(classTimeMatch[2])
        const endSection = parseInt(classTimeMatch[3])
        
        // 检查是否匹配当前时间段
        return dayName === weekday.name && startSection === (timeSlot.id * 2 - 1)
      })
      
      return {
        weekday: weekday,
        course: course
      }
    })
    
    return {
      timeSlot: timeSlot,
      dayCourses: dayCourses
    }
  })
  
  return result
})
</script>

<template>
  <div class="course-schedule-container">
    <div class="schedule-header">
      <h2>课程表</h2>
      <div class="semester-info">
        <el-select v-model="currentSemester" @change="fetchCourses" placeholder="选择学期" style="width: 200px">
          <el-option value="2023-2024-1" label="2023-2024 第一学期" />
          <el-option value="2023-2024-2" label="2023-2024 第二学期" />
          <el-option value="2024-2025-1" label="2024-2025 第一学期" />
          <el-option value="2024-2025-2" label="2024-2025 第二学期" />
          <el-option value="2025-2026-1" label="2025-2026 第一学期" />
          <el-option value="2025-2026-2" label="2025-2026 第二学期" />
        </el-select>
      </div>
    </div>
    
    <el-card shadow="hover" class="schedule-card" v-loading="loading">
      <div class="schedule-table">
        <div class="schedule-header-row">
          <div class="schedule-time-header">时间</div>
          <div class="schedule-day-header" v-for="day in ['周一', '周二', '周三', '周四', '周五', '周六', '周日']" :key="day">
            {{ day }}
          </div>
        </div>
        
        <div class="schedule-row" v-for="item in schedule" :key="item.timeSlot.id">
          <div class="schedule-time-cell">
            {{ item.timeSlot.name }}
          </div>
          <div class="schedule-course-cell" v-for="dayCourse in item.dayCourses" :key="dayCourse.weekday.id">
            <div v-if="dayCourse.course" class="course-item">
              <div class="course-name">{{ dayCourse.course.name }}</div>
              <div class="course-teacher">{{ dayCourse.course.teacherName }}</div>
              <div class="course-location">{{ dayCourse.course.classLocation }}</div>
            </div>
          </div>
        </div>
      </div>
    </el-card>
  </div>
</template>

<style scoped>
.course-schedule-container {
  padding: 20px;
}

.schedule-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
}

.schedule-header h2 {
  margin: 0;
  font-size: 22px;
}

.semester-info {
  font-size: 14px;
  color: #666;
}

.schedule-card {
  margin-bottom: 20px;
  overflow: auto;
}

.schedule-table {
  width: 100%;
  border-collapse: collapse;
}

.schedule-header-row {
  display: flex;
  border-bottom: 2px solid #e4e7ed;
}

.schedule-time-header {
  width: 100px;
  padding: 15px;
  text-align: center;
  font-weight: bold;
  border-right: 1px solid #e4e7ed;
  background-color: #f5f7fa;
}

.schedule-day-header {
  flex: 1;
  padding: 15px;
  text-align: center;
  font-weight: bold;
  border-right: 1px solid #e4e7ed;
  background-color: #f5f7fa;
}

.schedule-day-header:last-child {
  border-right: none;
}

.schedule-row {
  display: flex;
  border-bottom: 1px solid #e4e7ed;
}

.schedule-time-cell {
  width: 100px;
  padding: 15px;
  text-align: center;
  border-right: 1px solid #e4e7ed;
  background-color: #f5f7fa;
}

.schedule-course-cell {
  flex: 1;
  min-height: 120px;
  padding: 10px;
  border-right: 1px solid #e4e7ed;
  border-bottom: 1px solid #e4e7ed;
}

.schedule-course-cell:last-child {
  border-right: none;
}

.course-item {
  background-color: #ecf5ff;
  border-radius: 4px;
  padding: 10px;
  height: 100%;
  display: flex;
  flex-direction: column;
  justify-content: center;
}

.course-name {
  font-weight: bold;
  margin-bottom: 5px;
  font-size: 14px;
}

.course-teacher {
  font-size: 12px;
  color: #666;
  margin-bottom: 5px;
}

.course-location {
  font-size: 12px;
  color: #999;
}
</style> 