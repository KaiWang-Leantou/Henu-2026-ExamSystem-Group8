#!/usr/bin/env bash
# ============================================================
#  setup-db.sh —— 建库（执行 exam-mariadb.sql）
#  用法：bash setup-db.sh
#  前提：MariaDB 已安装并运行（bash install.sh 或 systemctl start mariadb）
#  可重复执行（SQL 内部使用 IF NOT EXISTS / INSERT IGNORE）
# ============================================================
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
SQL_FILE="$SCRIPT_DIR/exam-mariadb.sql"

echo "============================================================"
echo " 上机考试系统 —— 建库"
echo "============================================================"
echo

# ---------- 检查 SQL 文件 ----------
if [ ! -f "$SQL_FILE" ]; then
    echo "[FAIL] 找不到 $SQL_FILE"
    exit 1
fi

# ---------- 检查数据库服务 ----------
if ! systemctl is-active --quiet mariadb; then
    echo "[WARN] MariaDB 没有运行，尝试启动 ..."
    sudo systemctl start mariadb || {
        echo "[FAIL] MariaDB 启动失败，请先执行：sudo systemctl status mariadb"
        exit 1
    }
fi
echo "[INFO] MariaDB 运行中"
echo

# ---------- 执行 SQL ----------
echo "[1/2] 执行 exam-mariadb.sql ..."
echo

if [ "$(id -u)" -eq 0 ]; then
    mysql < "$SQL_FILE"
else
    sudo mysql < "$SQL_FILE"
fi

echo
echo "[2/2] 校验结果 ..."
RESULT="$(
    if [ "$(id -u)" -eq 0 ]; then
        mysql -N -B -e "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema='exam';"
    else
        sudo mysql -N -B -e "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema='exam';"
    fi
)"

echo "  exam 库中的表数量: $RESULT （期望 5）"
if [ "$RESULT" != "5" ]; then
    echo "[WARN] 表数量不是 5，请检查上面的 SQL 输出。"
fi

echo
echo "  应用账号验证:"
if [ "$(id -u)" -eq 0 ]; then
    mysql -N -B -e "SELECT tname, tadmin FROM exam.teacher;" 2>/dev/null || true
else
    sudo mysql -N -B -e "SELECT tname, tadmin FROM exam.teacher;" 2>/dev/null || true
fi

echo
echo "============================================================"
echo " 建库完成"
echo "   管理员账号: admin / 123456"
echo "   应用连库  : exam  / 123456"
echo "   下一步    : bash start.sh"
echo "============================================================"
