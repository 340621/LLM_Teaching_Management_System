import request from './request';

// 调用大模型 API 进行课程分析
export function analyzeCourse(courseName) {
  return request({
    url: '/api/ai/analyze-course',
    method: 'post',
    data: {
      courseName: courseName
    }
  });
}