<template>
  <div class="course-management-page">
    <div class="page-header">
      <h2>课程管理</h2>
    </div>
    
    <el-card shadow="hover" class="course-card">
      <el-table
        :data="courses"
        v-loading="loading"
        border
        stripe
        style="width: 100%"
      >
        <el-table-column prop="courseId" label="课程编号" min-width="100" sortable />
        <el-table-column prop="name" label="课程名称" min-width="150" sortable />
        <el-table-column prop="credit" label="学分" min-width="80" />
        <el-table-column prop="hours" label="学时" min-width="80" />
        <el-table-column prop="semester" label="学期" min-width="100" />
        <el-table-column prop="classTime" label="上课时间" min-width="120" />
        <el-table-column prop="classLocation" label="上课地点" min-width="120" />
        <el-table-column prop="currentStudents" label="已选人数" min-width="80" />
        <el-table-column prop="maxStudents" label="最大人数" min-width="80" />
        <el-table-column label="操作" min-width="150">
          <template #default="{row}">
            <el-button-group>
              <el-button 
                type="warning" 
                size="mini" 
                @click="handleCourseMaterials(row)"
              >
                课程资料
              </el-button>
              <el-button 
                type="info" 
                size="mini" 
                @click="handleStudentList(row)"
              >
                学生列表
              </el-button>
            </el-button-group>
          </template>
        </el-table-column>
      </el-table>
    </el-card>



    <!-- 课程资料对话框 -->
    <el-dialog
      v-model="detailDialogVisible"
      :title="`课程资料 - ${currentCourse?.name || ''}`"
      width="800px"
    >
      <div v-if="currentCourse" class="course-detail">
        <!-- 上传资料区域 -->
        <div class="upload-section">
          <h3>上传资料</h3>
          <el-form :model="uploadForm" label-width="100px">
            <el-form-item label="资料名称">
              <el-input v-model="uploadForm.name" placeholder="请输入资料名称" />
            </el-form-item>
            <el-form-item label="资料类型">
              <el-select v-model="uploadForm.type" placeholder="请选择资料类型">
                <el-option value="syllabus" label="教学大纲" />
                <el-option value="teaching_plan" label="教学计划" />
                <el-option value="courseware" label="课件" />
                <el-option value="assignment" label="作业" />
                <el-option value="reference" label="参考资料" />
              </el-select>
            </el-form-item>
            <el-form-item label="上传文件">
              <el-upload
                class="upload-demo"
                action="#"
                :auto-upload="false"
                :on-change="handleFileChange"
                :file-list="fileList"
                accept=".pdf,.doc,.docx,.ppt,.pptx,.xls,.xlsx"
                :limit="1"
              >
                <el-button type="primary">点击上传</el-button>
                <template #tip>
                  <div class="el-upload__tip">
                    请上传 PDF、Word、PowerPoint 或 Excel 文件
                  </div>
                </template>
              </el-upload>
            </el-form-item>
            <el-form-item label="资料描述">
              <el-input type="textarea" v-model="uploadForm.description" placeholder="请输入资料描述" />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" @click="handleUpload">上传</el-button>
              <el-button @click="resetUploadForm">取消</el-button>
            </el-form-item>
          </el-form>
        </div>
        
        <!-- 已上传资料区域 -->
        <div class="course-materials" v-if="courseMaterials.length > 0">
          <h3>已上传资料</h3>
          <el-table :data="courseMaterials" style="width: 100%">
            <el-table-column prop="name" label="资料名称" />
            <el-table-column prop="type" label="资料类型">
              <template #default="{row}">
                {{ getMaterialTypeLabel(row.type) }}
              </template>
            </el-table-column>
            <el-table-column prop="uploadTime" label="上传时间">
              <template #default="{row}">
                {{ new Date(row.uploadTime).toLocaleString() }}
              </template>
            </el-table-column>
            <el-table-column label="操作">
              <template #default="{row}">
                <el-button type="primary" size="mini" @click="handleDownload(row)">
                  下载
                </el-button>
                <el-button type="danger" size="mini" @click="handleDeleteMaterial(row)">
                  删除
                </el-button>
              </template>
            </el-table-column>
          </el-table>
        </div>
        <div v-else class="no-materials">
          <el-empty description="暂无课程资料" />
        </div>
      </div>
      <template #footer>
        <el-button @click="detailDialogVisible = false">关闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getTeacherCourses, uploadCourseMaterial, getCourseMaterials, downloadMaterial, deleteMaterial } from '@/api/teacher'
import { useUserStore } from '@/stores/user'

const router = useRouter()

const userStore = useUserStore()
const user = ref(userStore.getUser)

const courses = ref([])
const loading = ref(false)

// 上传资料相关
const uploadForm = reactive({
  courseId: '',
  name: '',
  type: '',
  description: ''
})
const fileList = ref([])

// 课程详情相关
const detailDialogVisible = ref(false)
const currentCourse = ref(null)
const courseMaterials = ref([])

const fetchCourses = async () => {
  if (!user.value || !user.value.teacherId) {
    ElMessage.warning('请先登录')
    return
  }
  
  loading.value = true
  try {
    const res = await getTeacherCourses(user.value.teacherId)
    if (res.code === 1) {
      // 只显示已批准的课程
      courses.value = res.data.filter(course => course.status === 'APPROVED') || []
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

const handleCourseMaterials = async (course) => {
  currentCourse.value = course
  uploadForm.courseId = course.courseId
  try {
    const res = await getCourseMaterials(course.courseId)
    if (res.code === 1) {
      courseMaterials.value = res.data || []
    } else {
      ElMessage.error(res.msg || '获取课程资料失败')
      courseMaterials.value = []
    }
  } catch (error) {
    console.error('Error fetching course materials:', error)
    ElMessage.error('获取课程资料失败')
    courseMaterials.value = []
  }
  detailDialogVisible.value = true
}

const handleStudentList = (course) => {
  router.push(`/teacher/student-list/${course.courseId}`)
}

const handleFileChange = (file) => {
  fileList.value = [file]
}

const handleUpload = async () => {
  if (!user.value || !user.value.teacherId) {
    ElMessage.warning('请先登录')
    return
  }
  
  if (!uploadForm.name || !uploadForm.type || fileList.value.length === 0) {
    ElMessage.warning('请填写完整的资料信息并选择文件')
    return
  }
  
  try {
    const formData = new FormData()
    formData.append('file', fileList.value[0].raw)
    formData.append('name', uploadForm.name)
    formData.append('type', uploadForm.type)
    formData.append('uploaderId', user.value.teacherId)
    
    const res = await uploadCourseMaterial(uploadForm.courseId, formData)
    if (res.code === 1) {
      ElMessage.success('资料上传成功')
      resetUploadForm()
      // 刷新课程资料列表
      if (currentCourse.value && currentCourse.value.courseId === uploadForm.courseId) {
        await handleCourseMaterials(currentCourse.value)
      }
    } else {
      ElMessage.error(res.msg || '上传资料失败')
    }
  } catch (error) {
    console.error('Error uploading material:', error)
    ElMessage.error('上传资料失败')
  }
}

const resetUploadForm = () => {
  uploadForm.name = ''
  uploadForm.type = ''
  uploadForm.description = ''
  fileList.value = []
}

const getMaterialTypeLabel = (type) => {
  const typeMap = {
    syllabus: '教学大纲',
    teaching_plan: '教学计划',
    courseware: '课件',
    assignment: '作业',
    reference: '参考资料'
  }
  return typeMap[type] || type
}

const handleDownload = async (material) => {
  try {
    const blob = await downloadMaterial(material.id)
    // 创建下载链接
    const link = document.createElement('a')
    link.href = URL.createObjectURL(blob)
    link.download = material.name
    document.body.appendChild(link)
    link.click()
    document.body.removeChild(link)
    // 释放 URL 对象
    URL.revokeObjectURL(link.href)
    ElMessage.success('下载成功')
  } catch (error) {
    console.error('Error downloading material:', error)
    ElMessage.error('下载失败')
  }
}

const handleDeleteMaterial = async (material) => {
  try {
    await ElMessageBox.confirm(
      `确定要删除资料 ${material.name} 吗？`,
      '删除确认',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )
    
    const res = await deleteMaterial(material.id)
    if (res.code === 1) {
      ElMessage.success('删除成功')
      // 刷新资料列表
      if (currentCourse.value) {
        await handleCourseMaterials(currentCourse.value)
      }
    } else {
      ElMessage.error(res.msg || '删除失败')
    }
  } catch (error) {
    if (error !== 'cancel') {
      console.error('Error deleting material:', error)
      ElMessage.error('删除失败')
    }
  }
}
</script>

<style scoped>
.course-management-page {
  padding: 20px;
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
}

.page-header h2 {
  margin: 0;
  font-size: 22px;
}

.course-card {
  margin-bottom: 20px;
}

.course-detail {
  padding: 20px 0;
}

.course-materials {
  margin-top: 30px;
}

.course-materials h3 {
  margin-bottom: 15px;
  font-size: 18px;
}

.no-materials {
  margin-top: 30px;
  padding: 30px 0;
}
</style>