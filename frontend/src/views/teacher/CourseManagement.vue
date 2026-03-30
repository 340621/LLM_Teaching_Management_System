<script setup>
import { ref, onMounted, reactive } from 'vue'
import { useUserStore } from '@/stores/user'
// 导入更新后的API
import { 
  getTeacherCourses, 
  proposeCourse, 
  updateProposedCourse, 
  proposeUpdateToApprovedCourse 
} from '@/api/teacher'
import { ElMessage, ElMessageBox } from 'element-plus'

const userStore = useUserStore()
const user = userStore.getUser

const courses = ref([])
const loading = ref(false)

// 课程表单 - 更新字段
const courseForm = reactive({
  courseId: '', // 课程编号
  name: '',     // 课程名称
  credit: null,  // 学分
  hours: null,   // 学时
  description: '', // 课程描述
  maxStudents: null, // 最大选课人数
  syllabus: '',      // 教学大纲
  textbook: '',      // 教材
  scheduleInfo: '',  // 时间安排
  semester: '',      // 学期
  classTime: '',     // 上课时间
  classLocation: '', // 上课地点
  weeks: [],         // 周数
  weekdays: [],      // 周几
  sections: [],      // 节次
  // teacherId will be set from userStore or currentCourse, status handled by API logic
})

// 对话框控制
const dialogVisible = ref(false)
const dialogMode = ref('create') // 'create', 'editPending', 'proposeUpdate'
const currentEditingCourse = ref(null) // Stores the course being edited/updated

// 获取教师课程列表
const fetchCourses = async () => {
  if (!user || !user.teacherId) {
    ElMessage.warning('教师信息不完整，无法获取课程列表');
    return;
  }
  loading.value = true
  try {
    // Assuming the backend returns a list of courses directly under `data` or `Result.success(data)` structure
    const response = await getTeacherCourses(user.teacherId)
    // Adapt this based on your actual API response structure for Result.java
    if (response && response.data) { // Assuming Result.java has { code, msg, data }
        courses.value = response.data
    } else if (response && response.code === 1 && response.data === null) { // Success but no data
        courses.value = [];
    } else {
      ElMessage.error(response.msg || '获取课程列表失败');
      courses.value = []; // Clear courses on error
    }
  } catch (error) {
    console.error("Error fetching courses:", error);
    ElMessage.error('获取课程列表出错: ' + (error.message || '请检查网络连接或联系管理员'));
    courses.value = [];
  } finally {
    loading.value = false
  }
}

const resetForm = () => {
  Object.keys(courseForm).forEach(key => {
    if (typeof courseForm[key] === 'string') {
      courseForm[key] = ''
    } else if (typeof courseForm[key] === 'number') {
      courseForm[key] = null
    } else if (Array.isArray(courseForm[key])) {
      courseForm[key] = []
    } else {
      courseForm[key] = null
    }
  });
  currentEditingCourse.value = null;
}

// 打开对话框
const openDialog = (mode, course = null) => {
  resetForm();
  dialogMode.value = mode;
  if (mode === 'create') {
    // Default values for new course if any, courseId can be set by user
  } else if (course) {
    currentEditingCourse.value = JSON.parse(JSON.stringify(course)); // Deep copy for editing
    Object.assign(courseForm, currentEditingCourse.value);
  }
  dialogVisible.value = true;
}

// 提交表单
const handleSubmit = async () => {
  if (!user || !user.teacherId) {
    ElMessage.error('教师ID未找到，无法提交');
    return;
  }



  const payload = { ...courseForm, teacherId: user.teacherId };
  let success = false;
  let message = '';

  try {
    let response;
    if (dialogMode.value === 'create') {
      response = await proposeCourse(payload);
      message = '新课程申请已提交';
    } else if (dialogMode.value === 'editPending') {
      if (!currentEditingCourse.value || !currentEditingCourse.value.courseId) return;
      response = await updateProposedCourse(currentEditingCourse.value.courseId, payload);
      message = '课程申请修改已提交';
    } else if (dialogMode.value === 'proposeUpdate') {
      if (!currentEditingCourse.value || !currentEditingCourse.value.courseId) return;
      response = await proposeUpdateToApprovedCourse(currentEditingCourse.value.courseId, payload);
      message = '对已批准课程的修改申请已提交';
    }

    // Assuming Result.java structure { code: 1 for success, msg: ..., data: ...}
    if (response && response.code === 1) {
      ElMessage.success(message);
      success = true;
    } else {
      ElMessage.error(response.msg || '操作失败');
    }
  } catch (error) {
    console.error("Form submission error:", error);
    ElMessage.error('操作出错: ' + (error.message || '请稍后再试'));
  }

  if (success) {
    dialogVisible.value = false;
    fetchCourses(); // Refresh list
  }
}

onMounted(() => {
  if (userStore.isAuthenticated && user) { // Ensure user is loaded
     fetchCourses();
  } else {
    // Handle case where user data might not be immediately available
    // Could use a watcher on userStore.user or an event
    ElMessage.warning('等待用户信息加载...');
    // Potentially call fetchCourses once user is available via a watcher or event system
  }
});

const getDialogTitle = () => {
  if (dialogMode.value === 'create') return '申请新课程';
  if (dialogMode.value === 'editPending') return '编辑课程申请';
  if (dialogMode.value === 'proposeUpdate') return '申请修改已批准课程';
  return '课程信息';
};

// 生成上课时间字符串
const generateClassTime = () => {
  if (courseForm.weeks.length > 0 && courseForm.weekdays.length > 0 && courseForm.sections.length > 0) {
    const weeksStr = courseForm.weeks.join(',');
    const weekdaysStr = courseForm.weekdays.join(',');
    const sectionsStr = courseForm.sections.join('-');
    courseForm.classTime = `第${weeksStr}周 ${weekdaysStr} ${sectionsStr}节`;
  } else {
    courseForm.classTime = '';
  }
};

// 切换周数选择
const toggleWeek = (week) => {
  const index = courseForm.weeks.indexOf(week);
  if (index === -1) {
    courseForm.weeks.push(week);
  } else {
    courseForm.weeks.splice(index, 1);
  }
  // 按数字顺序排序
  courseForm.weeks.sort((a, b) => parseInt(a) - parseInt(b));
  // 更新上课时间
  generateClassTime();
};

// 切换周几选择
const toggleWeekday = (day) => {
  const index = courseForm.weekdays.indexOf(day);
  if (index === -1) {
    courseForm.weekdays.push(day);
  } else {
    courseForm.weekdays.splice(index, 1);
  }
  // 更新上课时间
  generateClassTime();
};

// 切换节次选择
const toggleSection = (section) => {
  const index = courseForm.sections.indexOf(section);
  if (index === -1) {
    courseForm.sections.push(section);
  } else {
    courseForm.sections.splice(index, 1);
  }
  // 按数字顺序排序
  courseForm.sections.sort((a, b) => parseInt(a) - parseInt(b));
  // 更新上课时间
  generateClassTime();
};
</script>

<template>
  <div class="course-application">
    <div class="page-header">
      <h2>课程申请</h2>
      <el-button type="primary" @click="handleAdd">
        <el-icon><el-icon-plus /></el-icon>&nbsp;申请新课程
      </el-button>
    </div>
    
    <el-table :data="courses" v-loading="loading" border stripe style="width: 100%;">
      <el-table-column prop="courseId" label="课程编号" min-width="100" sortable />
      <el-table-column prop="name" label="课程名称" min-width="150" sortable />
      <el-table-column prop="credit" label="学分" min-width="80" />
      <el-table-column prop="hours" label="学时" min-width="80" />
      <el-table-column prop="semester" label="学期" min-width="100" />
      <el-table-column prop="classTime" label="上课时间" min-width="120" />
      <el-table-column prop="classLocation" label="上课地点" min-width="120" />
      <el-table-column prop="currentStudents" label="已选人数" min-width="80" />
      <el-table-column prop="maxStudents" label="最大人数" min-width="80" />
      <el-table-column prop="status" label="状态" min-width="100">
        <template #default="{row}">
          <el-tag 
            :type="row.status === 'APPROVED' ? 'success' : (row.status === 'PENDING_APPROVAL' ? 'warning' : (row.status === 'REJECTED' ? 'danger' : 'info'))"
          >
            {{ row.status === 'APPROVED' ? '已批准' : (row.status === 'PENDING_APPROVAL' ? '待审核' : (row.status === 'REJECTED' ? '已拒绝' : row.status)) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="rejectionReason" label="拒绝理由" min-width="120" />
      <el-table-column label="操作" min-width="200">
        <template #default="{row}">
          <el-button 
            v-if="row.status === 'PENDING_APPROVAL'"
            size="mini" 
            type="primary" 
            @click="openDialog('editPending', row)"
          >
            编辑
          </el-button>
          <el-button 
            v-if="row.status === 'APPROVED'"
            size="mini" 
            type="warning"
            @click="openDialog('proposeUpdate', row)"
          >
            修改
          </el-button>
          <el-button 
            v-if="row.status === 'REJECTED'"
            size="mini" 
            @click="openDialog('create', row)" 
          >
            重新申请
          </el-button>
          <!-- Add other actions like view details if needed -->
        </template>
      </el-table-column>
    </el-table>
    
    <!-- 课程信息对话框 -->
    <el-dialog 
      :title="getDialogTitle()" 
      v-model="dialogVisible"
      width="600px"
      :close-on-click-modal="false"
    >
      <el-form :model="courseForm" label-width="100px" ref="courseFormRef">
        <el-form-item label="课程编号" prop="courseId" required>
          <el-input v-model="courseForm.courseId" :disabled="dialogMode !== 'create'" placeholder="例如：C001" />
        </el-form-item>
        <el-form-item label="课程名称" prop="name" required>
          <el-input v-model="courseForm.name" />
        </el-form-item>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="学分" prop="credit" required>
              <el-input-number v-model="courseForm.credit" :min="0" :precision="1" style="width: 100%;" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="学时" prop="hours" required>
              <el-input-number v-model="courseForm.hours" :min="0" style="width: 100%;" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="最大人数" prop="maxStudents" required>
          <el-input-number v-model="courseForm.maxStudents" :min="0" style="width: 100%;" />
        </el-form-item>
        <el-form-item label="课程描述" prop="description">
          <el-input v-model="courseForm.description" type="textarea" rows="3" />
        </el-form-item>
        <el-form-item label="教学大纲" prop="syllabus">
          <el-input v-model="courseForm.syllabus" type="textarea" rows="3" placeholder="课程的主要内容、学习目标等" />
        </el-form-item>
        <el-form-item label="教材" prop="textbook">
          <el-input v-model="courseForm.textbook" placeholder="主要参考教材及作者" />
        </el-form-item>
        <el-form-item label="时间安排" prop="scheduleInfo">
          <el-input v-model="courseForm.scheduleInfo" placeholder="例如：每周一3-4节，X教学楼Y教室" />
        </el-form-item>
        <el-form-item label="学期" prop="semester">
          <el-select v-model="courseForm.semester" placeholder="请选择学期">
            <el-option value="2023-2024-1" label="2023-2024 第一学期" />
            <el-option value="2023-2024-2" label="2023-2024 第二学期" />
            <el-option value="2024-2025-1" label="2024-2025 第一学期" />
            <el-option value="2024-2025-2" label="2024-2025 第二学期" />
            <el-option value="2025-2026-1" label="2025-2026 第一学期" />
            <el-option value="2025-2026-2" label="2025-2026 第二学期" />
          </el-select>
        </el-form-item>
        <el-form-item label="上课周数" prop="weeks">
          <div class="selection-container">
            <el-tag
              v-for="week in 20"
              :key="week"
              :class="['selection-tag', { 'selected': courseForm.weeks.includes(week.toString()) }]"
              @click="toggleWeek(week.toString())"
            >
              {{ week }}
            </el-tag>
          </div>
        </el-form-item>
        <el-form-item label="上课周几" prop="weekdays">
          <div class="selection-container">
            <el-tag
              v-for="day in ['周一', '周二', '周三', '周四', '周五', '周六', '周日']"
              :key="day"
              :class="['selection-tag', { 'selected': courseForm.weekdays.includes(day) }]"
              @click="toggleWeekday(day)"
            >
              {{ day }}
            </el-tag>
          </div>
        </el-form-item>
        <el-form-item label="上课节次" prop="sections">
          <div class="selection-container">
            <el-tag
              v-for="section in 10"
              :key="section"
              :class="['selection-tag', { 'selected': courseForm.sections.includes(section.toString()) }]"
              @click="toggleSection(section.toString())"
            >
              {{ section }}
            </el-tag>
          </div>
        </el-form-item>
        <el-form-item label="上课地点" prop="classLocation">
          <el-input v-model="courseForm.classLocation" placeholder="例如：计算机楼 201" />
        </el-form-item>
      </el-form>
      
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSubmit">提交申请</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.course-management {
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
  font-weight: 600;
}

.selection-container {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 8px;
}

.selection-tag {
  cursor: pointer;
  padding: 4px 12px;
  border-radius: 16px;
  transition: all 0.3s ease;
  background-color: white !important;
  border: 1px solid #d9d9d9 !important;
  color: #333 !important;
}

.selection-tag:hover {
  opacity: 0.8;
  border-color: #409eff;
}

.selection-tag.selected {
  background-color: #409eff !important;
  border-color: #409eff !important;
  color: white !important;
}
</style>