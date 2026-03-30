<template>
  <div class="student-list-page">
    <el-card class="student-list-card">
      <template #header>
        <div class="card-header">
          <h2>课程学生列表</h2>
          <el-button type="primary" @click="goBack">返回</el-button>
        </div>
      </template>
      

      
      <el-table :data="students" style="width: 100%" v-loading="loading">
        <el-table-column prop="studentId" label="学号" min-width="120" />
        <el-table-column prop="studentName" label="姓名" min-width="100" />
        <el-table-column prop="gender" label="性别" min-width="80">
          <template #default="{row}">
            {{ row.gender === 'male' ? '男' : '女' }}
          </template>
        </el-table-column>
        <el-table-column prop="major" label="专业" min-width="120" />
        <el-table-column prop="className" label="班级" min-width="100" />
        <el-table-column prop="email" label="邮箱" min-width="150" />
        <el-table-column prop="phone" label="电话" min-width="120" />
      </el-table>
      
      <div v-if="students.length === 0 && !loading" class="no-students">
        <el-empty description="暂无学生" />
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElLoading } from 'element-plus'
import { getCourseById, getCourseStudents } from '@/api/teacher'
import { useUserStore } from '@/stores/user'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const courseId = ref(route.params.id)
const course = ref(null)
const students = ref([])
const loading = ref(false)

const fetchCourseInfo = async () => {
  try {
    loading.value = true
    const res = await getCourseById(courseId.value)
    if (res.code === 1) {
      course.value = res.data
    } else {
      ElMessage.error(res.msg || '获取课程信息失败')
    }
  } catch (error) {
    console.error('Error fetching course info:', error)
    ElMessage.error('获取课程信息失败')
  } finally {
    loading.value = false
  }
}

const fetchStudents = async () => {
  try {
    loading.value = true
    const res = await getCourseStudents(courseId.value)
    if (res.code === 1) {
      students.value = res.data || []
    } else {
      ElMessage.error(res.msg || '获取学生列表失败')
      students.value = []
    }
  } catch (error) {
    console.error('Error fetching students:', error)
    ElMessage.error('获取学生列表失败')
    students.value = []
  } finally {
    loading.value = false
  }
}

const goBack = () => {
  router.back()
}

onMounted(() => {
  fetchCourseInfo()
  fetchStudents()
})
</script>

<style scoped>
.student-list-page {
  padding: 20px;
  background-color: #f5f7fa;
  min-height: 100vh;
}

.student-list-card {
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

.course-info {
  margin-bottom: 20px;
}

.no-students {
  margin-top: 40px;
  text-align: center;
}
</style>