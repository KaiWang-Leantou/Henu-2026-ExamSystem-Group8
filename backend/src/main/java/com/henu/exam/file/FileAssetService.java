package com.henu.exam.file;

import java.time.LocalDateTime;
import java.util.List;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.henu.exam.entity.FileAsset;
import com.henu.exam.mapper.FileAssetMapper;
import org.springframework.stereotype.Service;

@Service
public class FileAssetService {

    private final FileAssetMapper fileAssetMapper;

    public FileAssetService(FileAssetMapper fileAssetMapper) {
        this.fileAssetMapper = fileAssetMapper;
    }

    public List<FileAsset> listByExam(Long examId) {
        return fileAssetMapper.selectList(new LambdaQueryWrapper<FileAsset>()
                .eq(FileAsset::getExamId, examId)
                .orderByAsc(FileAsset::getId));
    }

    public List<FileAsset> listByExamAndKind(Long examId, String kind) {
        return fileAssetMapper.selectList(new LambdaQueryWrapper<FileAsset>()
                .eq(FileAsset::getExamId, examId)
                .eq(FileAsset::getKind, kind)
                .orderByDesc(FileAsset::getId));
    }

    public FileAsset latestPaper(Long examId) {
        List<FileAsset> list = fileAssetMapper.selectList(new LambdaQueryWrapper<FileAsset>()
                .eq(FileAsset::getExamId, examId)
                .eq(FileAsset::getKind, "PAPER")
                .isNull(FileAsset::getStudentId)
                .orderByDesc(FileAsset::getId)
                .last("limit 1"));
        return list.isEmpty() ? null : list.get(0);
    }

    public List<FileAsset> listStudentAnswer(Long examId, Long studentId) {
        return fileAssetMapper.selectList(new LambdaQueryWrapper<FileAsset>()
                .eq(FileAsset::getExamId, examId)
                .eq(FileAsset::getStudentId, studentId)
                .orderByDesc(FileAsset::getId));
    }
    public FileAsset save(FileAsset asset) {
        asset.setUploadedAt(LocalDateTime.now());
        fileAssetMapper.insert(asset);
        return asset;
    }

    public void delete(Long id) {
        fileAssetMapper.deleteById(id);
    }

    public void deleteByExam(Long examId) {
        fileAssetMapper.delete(new LambdaQueryWrapper<FileAsset>()
                .eq(FileAsset::getExamId, examId));
    }
}
