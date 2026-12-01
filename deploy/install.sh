#!/usr/bin/env bash
# ============================================================
#  install.sh —— 在 Ubuntu 服务器上安装运行环境
#  作用：安装 JDK 8 + MariaDB，并做基本校验
#  用法：bash install.sh
#  可重复执行（幂等）
# ============================================================
set -euo pipefail

echo "============================================================"
echo " 上机考试系统 —— 环境安装"
echo "============================================================"
echo

# ---------- 0. 系统检查 ----------
if [ ! -f /etc/os-release ]; then
    echo "[FAIL] 无法识别系统版本（不是 Debian/Ubuntu）"
    exit 1
fi
. /etc/os-release
echo "[INFO] 系统: $PRETTY_NAME"
echo "[INFO] 架构: $(uname -m)"
echo

if [ "$(id -u)" -eq 0 ]; then
    SUDO=""
else
    SUDO="sudo"
fi

# ---------- 1. 更新源 ----------
echo "[1/4] 更新软件源 ..."
$SUDO apt-get update -y
echo

# ---------- 2. 安装 JDK 8 ----------
echo "[2/4] 安装 OpenJDK 8 ..."
if apt-cache policy openjdk-8-jdk 2>/dev/null | grep -q "Candidate: (none)"; then
    echo "[FAIL] 当前源里没有 openjdk-8-jdk。"
    echo "       如果系统是 Ubuntu 24.04 及以上，请换用 Ubuntu 22.04 镜像，"
    echo "       或手动安装 Temurin 8（https://adoptium.net/）。"
    exit 1
fi
$SUDO apt-get install -y openjdk-8-jdk
echo

# ---------- 3. 安装 MariaDB ----------
echo "[3/4] 安装 MariaDB ..."
$SUDO apt-get install -y mariadb-server
$SUDO systemctl enable mariadb >/dev/null 2>&1 || true
$SUDO systemctl start mariadb
echo

# ---------- 4. 其他工具 ----------
echo "[4/4] 安装常用工具（unzip / curl / net-tools）..."
$SUDO apt-get install -y unzip curl net-tools
echo

# ---------- 校验 ----------
echo "============================================================"
echo " 安装结果校验"
echo "============================================================"
JAVA_BIN="$(command -v java || true)"
if [ -z "$JAVA_BIN" ]; then
    echo "[FAIL] 找不到 java 命令"
    exit 1
fi
JAVA_HOME_AUTO="$(dirname "$(dirname "$(readlink -f "$JAVA_BIN")")")"
echo "  java 路径   : $JAVA_BIN"
echo "  JAVA_HOME   : $JAVA_HOME_AUTO"
echo -n "  java 版本   : "
java -version 2>&1 | head -1
echo -n "  MariaDB 状态: "
systemctl is-active mariadb
echo

echo "============================================================"
echo " 完成。下一步："
echo "   1) 上传 Tomcat 与项目文件（见 README.md）"
echo "   2) bash setup-db.sh    建库"
echo "   3) bash start.sh       启动"
echo "============================================================"
echo
echo "提示：如果 java 版本不是 1.8，请设置默认版本："
echo "  sudo update-alternatives --config java"
