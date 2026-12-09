package com.henu.exam.exam;

import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.henu.exam.common.BusinessException;

/**
 * 名单 CSV 解析。
 *
 * 兼容两种情况：
 * 1. Excel「另存为 CSV」在中文 Windows 下是 GBK 编码；
 * 2. 记事本/程序导出的可能是 UTF-8（可能带 BOM）。
 * 先尝试按 UTF-8 严格解码，失败则回退 GBK。
 *
 * 表头支持：学号/姓名/班级/座位号（也接受 sno/sname/sclass/seat），列顺序不限。
 */
public final class CsvStudentParser {

    public static final class Row {
        public final String sno;
        public final String sname;
        public final String sclass;
        public final String seatNo;

        public Row(String sno, String sname, String sclass, String seatNo) {
            this.sno = sno;
            this.sname = sname;
            this.sclass = sclass;
            this.seatNo = seatNo;
        }
    }

    private CsvStudentParser() {
    }

    public static List<Row> parse(byte[] bytes) {
        String text = decode(bytes);
        if (text.startsWith("\uFEFF")) {
            text = text.substring(1);
        }
        String[] lines = text.split("\\r?\\n");
        List<Row> rows = new ArrayList<>();
        if (lines.length == 0) {
            return rows;
        }

        int snoIdx = -1;
        int nameIdx = -1;
        int classIdx = -1;
        int seatIdx = -1;
        int startLine = 0;

        String[] header = split(lines[0]);
        if (looksLikeHeader(header)) {
            Map<String, Integer> map = new HashMap<>();
            for (int i = 0; i < header.length; i++) {
                map.put(header[i].trim().toLowerCase(), i);
            }
            snoIdx = pick(map, "学号", "sno", "number");
            nameIdx = pick(map, "姓名", "sname", "name");
            classIdx = pick(map, "班级", "sclass", "class");
            seatIdx = pick(map, "座位号", "座位", "seat", "seatno");
            startLine = 1;
        }
        if (snoIdx < 0) {
            snoIdx = 0;
        }
        if (nameIdx < 0) {
            nameIdx = 1;
        }

        for (int i = startLine; i < lines.length; i++) {
            String line = lines[i].trim();
            if (line.isEmpty()) {
                continue;
            }
            String[] cells = split(line);
            String sno = cell(cells, snoIdx);
            String sname = cell(cells, nameIdx);
            if (sno == null || sno.isBlank()) {
                continue;
            }
            rows.add(new Row(sno.trim(),
                    sname == null ? "" : sname.trim(),
                    cell(cells, classIdx),
                    cell(cells, seatIdx)));
        }
        if (rows.isEmpty()) {
            throw new BusinessException(422, "文件中没有解析到学生记录，请检查表头与内容");
        }
        return rows;
    }

    private static int pick(Map<String, Integer> map, String... keys) {
        for (String k : keys) {
            Integer idx = map.get(k.toLowerCase());
            if (idx != null) {
                return idx;
            }
        }
        return -1;
    }

    private static String cell(String[] cells, int idx) {
        if (idx < 0 || idx >= cells.length) {
            return null;
        }
        return cells[idx];
    }

    private static boolean looksLikeHeader(String[] header) {
        if (header.length == 0) {
            return false;
        }
        String first = header[0].trim().toLowerCase();
        return first.contains("学号") || "sno".equals(first) || "number".equals(first)
                || first.contains("姓名") || "sname".equals(first) || "name".equals(first);
    }

    /** 简单 CSV 拆分，支持双引号包裹。 */
    private static String[] split(String line) {
        List<String> out = new ArrayList<>();
        StringBuilder sb = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"') {
                if (quoted && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    sb.append('"');
                    i++;
                } else {
                    quoted = !quoted;
                }
            } else if ((c == ',' || c == '\t' || c == ';') && !quoted) {
                out.add(sb.toString());
                sb.setLength(0);
            } else {
                sb.append(c);
            }
        }
        out.add(sb.toString());
        return out.toArray(new String[0]);
    }

    private static String decode(byte[] bytes) {
        try {
            Charset utf8 = StandardCharsets.UTF_8;
            return utf8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(bytes))
                    .toString();
        } catch (CharacterCodingException e) {
            try {
                return Charset.forName("GBK").decode(ByteBuffer.wrap(bytes)).toString();
            } catch (Exception ex) {
                return new String(bytes, StandardCharsets.UTF_8);
            }
        }
    }
}
