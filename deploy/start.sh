#!/usr/bin/env bash
# ============================================================
#  start.sh —— 启动数据库 + Tomcat
#  用法：bash start.sh
#  可用环境变量覆盖：
#      CATALINA_HOME=/path/to/apache-tomcat-7.0.50
#      JAVA_HOME=/usr/lib/jvm/java-8-openjdk-amd64
#
#  说明：git 不跟踪空目录，clone 之后 logs/ temp/ work/ 可能不存在，
#        而 catalina.sh 启动时要写 logs/catalina.out，缺目录会直接失败。
#        本脚本会自动补齐这些目录。
# ============================================================
set -uo pipefail

# ---------- 1. 定位 CATALINA_HOME ----------
# 优先级：环境变量 > 仓库内 exam-bundle 下的 Tomcat > 家目录下的 Tomcat
if [ -z "${CATALINA_HOME:-}" ]; then
    SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
    REPO_ROOT="$(dirname "$SCRIPT_DIR")"
    for cand in \
        "$REPO_ROOT/exam-bundle/apache-tomcat-7.0.50" \
        "$HOME/apache-tomcat-7.0.50"
    do
        if [ -d "$cand" ]; then
            CATALINA_HOME="$cand"
            break
        fi
    done
    : "${CATALINA_HOME:=$HOME/apache-tomcat-7.0.50}"
fi
CATALINA_HOME="$(cd "$CATALINA_HOME" 2>/dev/null && pwd || echo "$CATALINA_HOME")"

# ---------- 2. 定位 JAVA_HOME（优先 JDK 根目录，避开 /jre）----------
if [ -z "${JAVA_HOME:-}" ]; then
    JAVA_BIN="$(command -v javac || command -v java || true)"
    if [ -z "$JAVA_BIN" ]; then
        echo "[FAIL] 找不到 java 命令，请先执行 bash install.sh"
        exit 1
    fi
    JAVA_HOME="$(dirname "$(dirname "$(readlink -f "$JAVA_BIN")")")"
    # 如果落在 .../jre 里，退一级回到 JDK 根目录
    if [ "$(basename "$JAVA_HOME")" = "jre" ]; then
        JAVA_HOME="$(dirname "$JAVA_HOME")"
    fi
fi
export JAVA_HOME

echo "============================================================"
echo " 上机考试系统 —— 启动"
echo "============================================================"
echo "  JAVA_HOME    : $JAVA_HOME"
echo "  CATALINA_HOME: $CATALINA_HOME"
echo

# ---------- 3. 校验目录 ----------
if [ ! -d "$CATALINA_HOME" ]; then
    echo "[FAIL] 找不到 Tomcat 目录：$CATALINA_HOME"
    echo "       请先 clone 仓库，或设置 CATALINA_HOME 环境变量"
    exit 1
fi
if [ ! -f "$CATALINA_HOME/bin/startup.sh" ]; then
    echo "[FAIL] $CATALINA_HOME 不像一个 Tomcat 目录（缺 bin/startup.sh）"
    exit 1
fi
if [ ! -f "$CATALINA_HOME/webapps/exam/WEB-INF/web.xml" ]; then
    echo "[FAIL] 没找到应用：$CATALINA_HOME/webapps/exam"
    echo "       请确认仓库完整（exam-bundle/apache-tomcat-7.0.50/webapps/exam）"
    exit 1
fi

# ---------- 4. 自动补齐运行时目录（关键修复）----------
echo "[0/3] 检查运行时目录 ..."
CREATED=0
for d in logs temp work; do
    if [ ! -d "$CATALINA_HOME/$d" ]; then
        mkdir -p "$CATALINA_HOME/$d" && echo "      创建 $d/"
        CREATED=1
    fi
done
mkdir -p "$CATALINA_HOME/webapps/exam/WEB-INF/incoming/student" \
         "$CATALINA_HOME/webapps/exam/WEB-INF/incoming/teacher" 2>/dev/null || true
if [ "$CREATED" = "0" ]; then
    echo "      logs/ temp/ work/ 均已存在"
fi
echo

# ---------- 5. 执行权限 ----------
if [ ! -x "$CATALINA_HOME/bin/startup.sh" ]; then
    echo "[INFO] 补上执行权限 ..."
    chmod +x "$CATALINA_HOME"/bin/*.sh 2>/dev/null || true
fi

# ---------- 6. 启动数据库 ----------
echo "[1/3] 启动 MariaDB ..."
if systemctl is-active --quiet mariadb; then
    echo "      已在运行"
else
    sudo systemctl start mariadb
    echo "      已启动"
fi
echo

# ---------- 7. 启动 Tomcat ----------
echo "[2/3] 启动 Tomcat ..."
if ! "$CATALINA_HOME/bin/startup.sh"; then
    echo "      [WARN] startup.sh 返回非 0，继续检查端口和日志 ..."
fi
echo

# ---------- 8. 等待并验证 ----------
echo "[3/3] 等待 8080 就绪（最多 60 秒）..."
READY=0
for i in $(seq 1 60); do
    if ss -lnt 2>/dev/null | grep -q ':8080'; then
        READY=1
        break
    fi
    sleep 1
done

echo
if [ "$READY" = "1" ]; then
    echo "  8080 : 监听中 OK"
else
    echo "  8080 : 未监听 FAIL"
    echo
    echo "  ---------- 最近 30 行 catalina.out ----------"
    tail -30 "$CATALINA_HOME/logs/catalina.out" 2>/dev/null || echo "  (没有 catalina.out，Tomcat 可能根本没起来)"
    echo "  ---------------------------------------------"
fi
echo -n "  3306 : "
if ss -lnt 2>/dev/null | grep -q ':3306'; then echo "监听中 OK"; else echo "未监听 FAIL"; fi

# ---------- 9. 访问地址 ----------
PUB_IP="$(curl -s -m 3 http://checkip.amazonaws.com 2>/dev/null || true)"
LAN_IP="$(hostname -I 2>/dev/null | awk '{print $1}')"
echo
echo "============================================================"
echo " 访问地址"
echo "============================================================"
if [ -n "$PUB_IP" ]; then
    echo "  公网访问: http://$PUB_IP:8080/exam/"
fi
if [ -n "$LAN_IP" ]; then
    echo "  内网访问: http://$LAN_IP:8080/exam/"
fi
echo "  本机测试: curl -I http://127.0.0.1:8080/exam/"
echo
echo "  管理员：admin / 123456"
echo
echo "  停止服务请用： bash stop.sh"
echo "============================================================"

if [ "$READY" != "1" ]; then
    exit 1
fi
exit 0
