<script setup>
import { ref, onMounted, computed } from 'vue'
import { getSelectionsByStudentId, dropCourse } from '@/api/courseSelection'
import { getCourseMaterials, downloadMaterial } from '@/api/course'
import { useUserStore } from '@/stores/user'
import { ElMessage, ElMessageBox } from 'element-plus'

const userStore = useUserStore()
const user = computed(() => userStore.getUser)

const myCourses = ref([])
const loading = ref(false)
const dropLoading = ref(false)
const activeTab = ref('courses')
const selectedCourse = ref(null)
const courseMaterials = ref([])
const materialsLoading = ref(false)
const activeMaterialType = ref('all')

const fetchMyCourses = async () => {
  if (!user.value || !user.value.studentId) {
    ElMessage.warning('请先登录')
    return
  }
  
  loading.value = true
  try {
    const res = await getSelectionsByStudentId(user.value.studentId)
    if (res.code === 1) {
      myCourses.value = res.data || []
    } else {
      ElMessage.error(res.msg || '获取我的课程失败')
    }
  } catch (error) {
    console.error('Error fetching my courses:', error)
    ElMessage.error('获取我的课程失败')
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  fetchMyCourses()
})

const handleDrop = async (course) => {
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
      // 更新课程列表
      await fetchMyCourses()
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

const handleViewMaterials = async (course) => {
  selectedCourse.value = course
  activeTab.value = 'materials'
  await fetchCourseMaterials(course.courseId)
}

const fetchCourseMaterials = async (courseId) => {
  materialsLoading.value = true
  try {
    const res = await getCourseMaterials(courseId)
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
  } finally {
    materialsLoading.value = false
  }
}

const handleDownloadMaterial = async (material) => {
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

const filteredMaterials = (type) => {
  if (type === 'all') {
    return courseMaterials.value
  }
  return courseMaterials.value.filter(material => material.type === type)
}

const totalCredits = computed(() => {
  return myCourses.value.reduce((sum, course) => sum + (course.credit || 0), 0)
})
</script>

<template>
  <div class="my-courses-container">
    <div class="course-header">
      <div>
        <h2>我的课程</h2>
        <p class="credit-info">总学分: {{ totalCredits }}</p>
      </div>
      <el-button type="primary" @click="fetchMyCourses">刷新</el-button>
    </div>
    
    <el-card shadow="hover" class="course-card">
      <el-tabs v-model="activeTab">
        <el-tab-pane label="课程列表" name="courses">
          <el-table
            :data="myCourses"
            border
            stripe
            style="width: 100%"
            v-loading="loading"
            :header-cell-style="{ textAlign: 'center' }"
            :cell-style="{ textAlign: 'center' }"
          >
            <el-table-column prop="courseId" label="课程编号" min-width="100" />
            <el-table-column prop="courseName" label="课程名称" min-width="150" />
            <el-table-column prop="credit" label="学分" min-width="80" />
            <el-table-column prop="teacherName" label="授课教师" min-width="100" />
            <el-table-column label="操作" min-width="100">
              <template #default="{ row }">
                <el-button
                  type="primary"
                  size="small"
                  @click="handleViewMaterials(row)"
                >
                  课程资料
                </el-button>
              </template>
            </el-table-column>
          </el-table>
          
          <div v-if="myCourses.length === 0 && !loading" class="empty-data">
            <el-empty description="暂无选课记录" />
          </div>
        </el-tab-pane>
        <el-tab-pane label="课程资料" name="materials" v-if="selectedCourse">
          <div class="course-materials">
            <h3>{{ selectedCourse.courseName }} - 课程资料</h3>
            <el-tabs v-model="activeMaterialType">
              <el-tab-pane label="全部" name="all">
                <el-table :data="courseMaterials" style="width: 100%" v-loading="materialsLoading">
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
                      <el-button type="primary" size="small" @click="handleDownloadMaterial(row)">
                        下载
                      </el-button>
                    </template>
                  </el-table-column>
                </el-table>
              </el-tab-pane>
              <el-tab-pane label="教学大纲" name="syllabus">
                <el-table :data="filteredMaterials('syllabus')" style="width: 100%" v-loading="materialsLoading">
                  <el-table-column prop="name" label="资料名称" />
                  <el-table-column prop="uploadTime" label="上传时间">
                    <template #default="{row}">
                      {{ new Date(row.uploadTime).toLocaleString() }}
                    </template>
                  </el-table-column>
                  <el-table-column label="操作">
                    <template #default="{row}">
                      <el-button type="primary" size="small" @click="handleDownloadMaterial(row)">
                        下载
                      </el-button>
                    </template>
                  </el-table-column>
                </el-table>
              </el-tab-pane>
              <el-tab-pane label="课件" name="courseware">
                <el-table :data="filteredMaterials('courseware')" style="width: 100%" v-loading="materialsLoading">
                  <el-table-column prop="name" label="资料名称" />
                  <el-table-column prop="uploadTime" label="上传时间">
                    <template #default="{row}">
                      {{ new Date(row.uploadTime).toLocaleString() }}
                    </template>
                  </el-table-column>
                  <el-table-column label="操作">
                    <template #default="{row}">
                      <el-button type="primary" size="small" @click="handleDownloadMaterial(row)">
                        下载
                      </el-button>
                    </template>
                  </el-table-column>
                </el-table>
              </el-tab-pane>
              <el-tab-pane label="作业" name="assignment">
                <el-table :data="filteredMaterials('assignment')" style="width: 100%" v-loading="materialsLoading">
                  <el-table-column prop="name" label="资料名称" />
                  <el-table-column prop="uploadTime" label="上传时间">
                    <template #default="{row}">
                      {{ new Date(row.uploadTime).toLocaleString() }}
                    </template>
                  </el-table-column>
                  <el-table-column label="操作">
                    <template #default="{row}">
                      <el-button type="primary" size="small" @click="handleDownloadMaterial(row)">
                        下载
                      </el-button>
                    </template>
                  </el-table-column>
                </el-table>
              </el-tab-pane>
              <el-tab-pane label="参考资料" name="reference">
                <el-table :data="filteredMaterials('reference')" style="width: 100%" v-loading="materialsLoading">
                  <el-table-column prop="name" label="资料名称" />
                  <el-table-column prop="uploadTime" label="上传时间">
                    <template #default="{row}">
                      {{ new Date(row.uploadTime).toLocaleString() }}
                    </template>
                  </el-table-column>
                  <el-table-column label="操作">
                    <template #default="{row}">
                      <el-button type="primary" size="small" @click="handleDownloadMaterial(row)">
                        下载
                      </el-button>
                    </template>
                  </el-table-column>
                </el-table>
              </el-tab-pane>
            </el-tabs>
            <div v-if="courseMaterials.length === 0 && !materialsLoading" class="empty-data">
              <el-empty description="暂无课程资料" />
            </div>
          </div>
        </el-tab-pane>
      </el-tabs>
    </el-card>
  </div>
</template>

<style scoped>
.my-courses-container {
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

.credit-info {
  margin-top: 8px;
  color: #606266;
}

.course-card {
  margin-bottom: 20px;
}

.empty-data {
  padding: 30px 0;
}
</style> 