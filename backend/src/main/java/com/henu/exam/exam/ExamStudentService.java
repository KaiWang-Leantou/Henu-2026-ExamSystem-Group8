package com.henu.exam.exam;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.henu.exam.common.BusinessException;
import com.henu.exam.common.PageResult;
import com.henu.exam.entity.Exam;
import com.henu.exam.entity.ExamStudent;
import com.henu.exam.exam.dto.ExamStudentVO;
import com.henu.exam.exam.dto.ImportResult;
import com.henu.exam.exam.dto.StudentAddRequest;
import com.henu.exam.mapper.ExamStudentMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ExamStudentService {

    private final ExamStudentMapper examStudentMapper;
    private final ExamService examService;

    public ExamStudentService(ExamStudentMapper examStudentMapper, ExamService examService) {
        this.examStudentMapper = examStudentMapper;
        this.examService = examService;
    }

    public PageResult<ExamStudentVO> page(Long examId, Long teacherId, boolean admin,
                                          int page, int size, String keyword) {
        examService.getOwned(examId, teacherId, admin);
        LambdaQueryWrapper<ExamStudent> wrapper = new LambdaQueryWrapper<ExamStudent>()
                .eq(ExamStudent::getExamId, examId)
                .orderByAsc(ExamStudent::getSno);
        if (keyword != null && !keyword.isBlank()) {
            String k = keyword.trim();
            wrapper.and(w -> w.like(ExamStudent::getSno, k)
                    .or().like(ExamStudent::getSname, k)
                    .or().like(ExamStudent::getSeatNo, k));
        }
        Page<ExamStudent> result = examStudentMapper.selectPage(
                new Page<>(Math.max(page, 1), Math.min(Math.max(size, 1), 500)), wrapper);
        return PageResult.of(result.getTotal(),
                result.getRecords().stream().map(ExamStudentVO::from).toList());
    }

    @Transactional
    public void add(Long examId, Long teacherId, boolean admin, StudentAddRequest request) {
        Exam exam = examService.getOwned(examId, teacherId, admin);
        ensureEditable(exam);
        String sno = request.getSno().trim();
        Long exists = examStudentMapper.selectCount(new LambdaQueryWrapper<ExamStudent>()
                .eq(ExamStudent::getExamId, examId).eq(ExamStudent::getSno, sno));
        if (exists != null && exists > 0) {
            throw new BusinessException(409, "学号已存在: " + sno);
        }
        ExamStudent student = new ExamStudent();
        student.setExamId(examId);
        student.setSno(sno);
        student.setSname(request.getSname().trim());
        student.setSclass(request.getSclass());
        student.setSeatNo(request.getSeatNo());
        student.setStatus("UNBOUND");
        examStudentMapper.insert(student);
    }

    @Transactional
    public void update(Long examId, Long studentId, Long teacherId, boolean admin,
                       StudentAddRequest request) {
        Exam exam = examService.getOwned(examId, teacherId, admin);
        ensureEditable(exam);
        ExamStudent student = examStudentMapper.selectById(studentId);
        if (student == null || !student.getExamId().equals(examId)) {
            throw new BusinessException(404, "考生不存在");
        }
        ExamStudent patch = new ExamStudent();
        patch.setId(studentId);
        patch.setSname(request.getSname().trim());
        patch.setSclass(request.getSclass());
        patch.setSeatNo(request.getSeatNo());
        examStudentMapper.updateById(patch);
    }

    @Transactional
    public void delete(Long examId, Long studentId, Long teacherId, boolean admin) {
        Exam exam = examService.getOwned(examId, teacherId, admin);
        ensureEditable(exam);
        ExamStudent student = examStudentMapper.selectById(studentId);
        if (student == null || !student.getExamId().equals(examId)) {
            throw new BusinessException(404, "考生不存在");
        }
        examStudentMapper.deleteById(studentId);
    }

    @Transactional
    public ImportResult importCsv(Long examId, Long teacherId, boolean admin, byte[] bytes) {
        Exam exam = examService.getOwned(examId, teacherId, admin);
        ensureEditable(exam);

        return importRows(examId, teacherId, admin, CsvStudentParser.parse(bytes));
    }

    /** CSV 与 Excel 共用的入库逻辑 */
    @Transactional
    public ImportResult importRows(Long examId, Long teacherId, boolean admin,
                                   List<CsvStudentParser.Row> rows) {
        Exam exam = examService.getOwned(examId, teacherId, admin);
        ensureEditable(exam);
        Set<String> seen = new HashSet<>();
        for (ExamStudent s : examStudentMapper.selectList(new LambdaQueryWrapper<ExamStudent>()
                .eq(ExamStudent::getExamId, examId))) {
            seen.add(s.getSno());
        }

        ImportResult result = new ImportResult();
        result.setTotal(rows.size());
        for (CsvStudentParser.Row row : rows) {
            if (row.sno.isBlank() || row.sname.isBlank()) {
                result.addError("跳过空行或缺少姓名：" + row.sno);
                result.setSkipped(result.getSkipped() + 1);
                continue;
            }
            if (!seen.add(row.sno)) {
                result.addError("学号重复，已跳过：" + row.sno);
                result.setSkipped(result.getSkipped() + 1);
                continue;
            }
            ExamStudent student = new ExamStudent();
            student.setExamId(examId);
            student.setSno(clean(row.sno));
            student.setSname(clean(row.sname));
            student.setSclass(clean(row.sclass));
            student.setSeatNo(clean(row.seatNo));
            student.setStatus("UNBOUND");
            examStudentMapper.insert(student);
            result.setInserted(result.getInserted() + 1);
        }
        return result;
    }

    /** 统一清洗：去首尾空白、合并连续空格，避免同一班级被拆成多个 */
    private static String clean(String raw) {
        if (raw == null) {
            return null;
        }
        String v = raw.trim().replaceAll("\\s+", " ");
        return v.isEmpty() ? null : v;
    }

    private void ensureEditable(Exam exam) {
        if (!ExamStatus.of(exam.getStatus()).isEditable()) {
            throw new BusinessException(409, "考试已开始或结束，不能再修改名单");
        }
    }
}
