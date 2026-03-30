<script setup>
import { ref, onMounted, computed } from 'vue'
import { useRouter } from 'vue-router'
import { getAllCourses } from '@/api/course'
import { selectCourse, getSelectionsByStudentId, dropCourse } from '@/api/courseSelection'
import { useUserStore } from '@/stores/user'
import { ElMessage, ElMessageBox, ElDialog } from 'element-plus'

const userStore = useUserStore()
const user = computed(() => userStore.getUser)
const router = useRouter()

const courses = ref([])
const loading = ref(false)
const searchQuery = ref('')
const selectLoading = ref(false)

// 已选课程相关
const selectedCoursesDialogVisible = ref(false)
const selectedCourses = ref([])
const selectedCoursesLoading = ref(false)
const dropLoading = ref(false)

const fetchCourses = async () => {
  loading.value = true
  try {
    const res = await getAllCourses()
    if (res.code === 1) {
      courses.value = res.data || []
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

const filteredCourses = computed(() => {
  if (!searchQuery.value) return courses.value
  
  const query = searchQuery.value.toLowerCase()
  return courses.value.filter(course => 
    course.courseId.toLowerCase().includes(query) ||
    course.name.toLowerCase().includes(query) ||
    (course.teacherName && course.teacherName.toLowerCase().includes(query))
  )
})

const formatAvailability = (course) => {
  const available = course.maxStudents - course.currentStudents
  const percentage = Math.round((course.currentStudents / course.maxStudents) * 100)
  return `${course.currentStudents}/${course.maxStudents} (${percentage}%)`
}

const handleSelect = async (course) => {
  if (!user.value || !user.value.studentId) {
    ElMessage.warning('请先登录')
    return
  }
  
  if (course.currentStudents >= course.maxStudents) {
    ElMessage.warning('该课程已满')
    return
  }
  
  try {
    await ElMessageBox.confirm(
      `确定要选择 ${course.name} 课程吗？`,
      '选课确认',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )
    
    selectLoading.value = true
    const res = await selectCourse(user.value.studentId, course.courseId)
    
    if (res.code === 1) {
      ElMessage.success('选课成功')
      // 更新课程列表
      await fetchCourses()
    } else {
      ElMessage.error(res.msg || '选课失败')
    }
  } catch (error) {
    if (error !== 'cancel') {
      console.error('Error selecting course:', error)
      ElMessage.error('选课失败')
    }
  } finally {
    selectLoading.value = false
  }
}

const isAvailable = (course) => {
  return course.currentStudents < course.maxStudents
}

const handleCourseDetail = (course) => {
  router.push({
    path: '/course/analysis',
    query: { courseId: course.courseId, courseName: course.name }
  })
}

// 获取已选课程
const fetchSelectedCourses = async () => {
  if (!user.value || !user.value.studentId) {
    ElMessage.warning('请先登录')
    return
  }
  
  selectedCoursesLoading.value = true
  try {
    const res = await getSelectionsByStudentId(user.value.studentId)
    if (res.code === 1) {
      selectedCourses.value = res.data || []
    } else {
      ElMessage.error(res.msg || '获取已选课程失败')
      selectedCourses.value = []
    }
  } catch (error) {
    console.error('Error fetching selected courses:', error)
    ElMessage.error('获取已选课程失败')
    selectedCourses.value = []
  } finally {
    selectedCoursesLoading.value = false
  }
}

// 打开已选课程对话框
const handleOpenSelectedCourses = () => {
  fetchSelectedCourses()
  selectedCoursesDialogVisible.value = true
}

// 退课
const handleDropCourse = async (course) => {
  if (!user.value || !user.value.studentId) {
    ElMessage.warning('请先登录')
    return
  }
  
  try {
    await ElMessageBox.confirm(
      `确定要退选 ${course.courseName} 课程吗？`,
      '退课确认',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )
    
    dropLoading.value = true
    const res = await dropCourse(user.value.studentId, course.courseId)
    
    if (res.code === 1) {
      ElMessage.success('退课成功')
      // 更新已选课程列表
      await fetchSelectedCourses()
      // 更新课程列表
      await fetchCourses()
    } else {
      ElMessage.error(res.msg || '退课失败')
    }
  } catch (error) {
    if (error !== 'cancel') {
      console.error('Error dropping course:', error)
      ElMessage.error('退课失败')
    }
  } finally {
    dropLoading.value = false
  }
}
</script>

<template>
  <div class="course-selection-container">
    <div class="course-header">
      <h2>选课中心</h2>
      <div class="header-right">
        <el-button type="primary" @click="handleOpenSelectedCourses">
          已选课程
        </el-button>
        <el-input
          v-model="searchQuery"
          placeholder="搜索课程"
          prefix-icon="el-icon-search"
          clearable
          style="width: 300px; margin-left: 10px"
        />
      </div>
    </div>
    
    <el-card shadow="hover" class="course-card">
      <el-table
        :data="filteredCourses"
        border
        style="width: 100%"
        v-loading="loading"
      >
        <el-table-column prop="courseId" label="课程编号" min-width="100" />
        <el-table-column prop="name" label="课程名称" min-width="150" />
        <el-table-column prop="credit" label="学分" min-width="80" />
        <el-table-column prop="hours" label="学时" min-width="80" />
        <el-table-column prop="teacherName" label="授课教师" min-width="100" />
        <el-table-column prop="semester" label="学期" min-width="100" />
        <el-table-column prop="classTime" label="上课时间" min-width="120" />
        <el-table-column prop="classLocation" label="上课地点" min-width="120" />
        <el-table-column prop="description" label="课程描述" min-width="200"/>
        <el-table-column label="选课人数" min-width="100">
          <template #default="{ row }">
            {{ formatAvailability(row) }}
          </template>
        </el-table-column>
        <el-table-column label="课程详情" min-width="100">
          <template #default="{ row }">
            <el-button
              type="info"
              size="small"
              @click="handleCourseDetail(row)"
            >
              课程详情
            </el-button>
          </template>
        </el-table-column>
        <el-table-column label="操作" min-width="100">
          <template #default="{ row }">
            <el-button
              type="primary"
              size="small"
              :disabled="!isAvailable(row)"
              :loading="selectLoading"
              @click="handleSelect(row)"
            >
              选课
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>
    
    <!-- 已选课程对话框 -->
    <el-dialog
      v-model="selectedCoursesDialogVisible"
      title="已选课程"
      width="800px"
    >
      <el-table
        :data="selectedCourses"
        border
        style="width: 100%"
        v-loading="selectedCoursesLoading"
      >
        <el-table-column prop="courseId" label="课程编号" min-width="100" />
        <el-table-column prop="courseName" label="课程名称" min-width="150" />
        <el-table-column prop="credit" label="学分" min-width="80" />
        <el-table-column prop="teacherName" label="授课教师" min-width="100" />
        <el-table-column prop="selectionTime" label="选课时间" min-width="150">
          <template #default="{ row }">
            {{ new Date(row.selectionTime).toLocaleString() }}
          </template>
        </el-table-column>
        <el-table-column label="操作" min-width="100">
          <template #default="{ row }">
            <el-button
              type="danger"
              size="small"
              :loading="dropLoading"
              @click="handleDropCourse(row)"
            >
              退课
            </el-button>
          </template>
        </el-table-column>
      </el-table>
      <div v-if="selectedCourses.length === 0 && !selectedCoursesLoading" class="empty-data">
        <el-empty description="暂无选课记录" />
      </div>
      <template #footer>
        <el-button @click="selectedCoursesDialogVisible = false">关闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.course-selection-container {
  padding: 20px;
}

.course-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
}

.course-header h2 {
  margin: 0;
  font-size: 22px;
}

.header-right {
  display: flex;
  align-items: center;
}

.empty-data {
  padding: 30px 0;
  text-align: center;
}

.course-card {
  margin-bottom: 20px;
}
</style> 