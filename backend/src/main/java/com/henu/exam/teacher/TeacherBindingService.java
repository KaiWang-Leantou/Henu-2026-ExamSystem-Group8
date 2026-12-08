package com.henu.exam.teacher;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.henu.exam.common.BusinessException;
import com.henu.exam.entity.Binding;
import com.henu.exam.entity.ExamStudent;
import com.henu.exam.mapper.BindingMapper;
import com.henu.exam.mapper.ExamStudentMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TeacherBindingService {

    private final BindingMapper bindingMapper;
    private final ExamStudentMapper examStudentMapper;

    public TeacherBindingService(BindingMapper bindingMapper, ExamStudentMapper examStudentMapper) {
        this.bindingMapper = bindingMapper;
        this.examStudentMapper = examStudentMapper;
    }

    /** 名单 + 绑定信息：谁在哪个 IP。 */
    public List<Map<String, Object>> list(Long examId) {
        List<ExamStudent> students = examStudentMapper.selectList(
                new LambdaQueryWrapper<ExamStudent>()
                        .eq(ExamStudent::getExamId, examId)
                        .orderByAsc(ExamStudent::getSno));
        Map<Long, Binding> bindings = new LinkedHashMap<>();
        for (Binding b : bindingMapper.selectList(new LambdaQueryWrapper<Binding>()
                .eq(Binding::getExamId, examId))) {
            bindings.put(b.getStudentId(), b);
        }

        List<Map<String, Object>> rows = new ArrayList<>();
        for (ExamStudent s : students) {
            Binding b = bindings.get(s.getId());
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("studentId", s.getId());
            row.put("sno", s.getSno());
            row.put("sname", s.getSname());
            row.put("sclass", s.getSclass());
            row.put("seatNo", s.getSeatNo());
            row.put("status", s.getStatus());
            row.put("ip", b == null ? null : b.getIp());
            row.put("boundAt", b == null ? null : b.getFirstAt());
            row.put("lastAt", b == null ? null : b.getLastAt());
            row.put("submittedAt", s.getSubmittedAt());
            rows.add(row);
        }
        return rows;
    }

    @Transactional
    public void unlockByStudent(Long examId, Long studentId) {
        int n = bindingMapper.delete(new LambdaQueryWrapper<Binding>()
                .eq(Binding::getExamId, examId)
                .eq(Binding::getStudentId, studentId));
        if (n == 0) {
            throw new BusinessException(404, "该学号没有绑定记录");
        }
    }

    @Transactional
    public void unlockByIp(Long examId, String ip) {
        int n = bindingMapper.delete(new LambdaQueryWrapper<Binding>()
                .eq(Binding::getExamId, examId)
                .eq(Binding::getIp, ip));
        if (n == 0) {
            throw new BusinessException(404, "该 IP 没有绑定记录");
        }
    }

    @Transactional
    public void clear(Long examId) {
        bindingMapper.delete(new LambdaQueryWrapper<Binding>().eq(Binding::getExamId, examId));
    }
}
