#!/usr/bin/env bash
# ============================================================
#  start.sh —— 启动数据库 + Tomcat
#  用法：bash start.sh
#  可用环境变量覆盖：
#      CATALINA_HOME=/path/to/apache-tomcat-7.0.50
#      JAVA_HOME=/usr/lib/jvm/java-8-openjdk-amd64
# ============================================================
set -euo pipefail

CATALINA_HOME="${CATALINA_HOME:-$HOME/apache-tomcat-7.0.50}"

# ---------- 自动探测 JAVA_HOME ----------
if [ -z "${JAVA_HOME:-}" ]; then
    JAVA_BIN="$(command -v java || true)"
    if [ -z "$JAVA_BIN" ]; then
        echo "[FAIL] 找不到 java 命令，请先执行 bash install.sh"
        exit 1
    fi
    JAVA_HOME="$(dirname "$(dirname "$(readlink -f "$JAVA_BIN")")")"
fi
export JAVA_HOME

echo "============================================================"
echo " 上机考试系统 —— 启动"
echo "============================================================"
echo "  JAVA_HOME   : $JAVA_HOME"
echo "  CATALINA_HOME: $CATALINA_HOME"
echo

# ---------- 校验 ----------
if [ ! -d "$CATALINA_HOME" ]; then
    echo "[FAIL] 找不到 Tomcat 目录：$CATALINA_HOME"
    echo "       请先上传 Tomcat（见 README.md 第 2 节）"
    exit 1
fi
if [ ! -f "$CATALINA_HOME/webapps/exam/WEB-INF/web.xml" ]; then
    echo "[FAIL] 没找到应用：$CATALINA_HOME/webapps/exam"
    echo "       请先上传 webapps/exam（见 README.md 第 2 节）"
    exit 1
fi
if [ ! -x "$CATALINA_HOME/bin/startup.sh" ]; then
    echo "[INFO] 补上执行权限 ..."
    chmod +x "$CATALINA_HOME"/bin/*.sh
fi

# ---------- 1. 启动数据库 ----------
echo "[1/3] 启动 MariaDB ..."
if systemctl is-active --quiet mariadb; then
    echo "      已在运行"
else
    sudo systemctl start mariadb
    echo "      已启动"
fi
echo

# ---------- 2. 启动 Tomcat ----------
echo "[2/3] 启动 Tomcat ..."
"$CATALINA_HOME/bin/startup.sh"
echo

# ---------- 3. 等待并验证 ----------
echo "[3/3] 等待端口就绪（最多 60 秒）..."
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
    echo "         查看日志：tail -50 $CATALINA_HOME/logs/catalina.out"
fi
echo -n "  3306 : "
if ss -lnt 2>/dev/null | grep -q ':3306'; then echo "监听中 OK"; else echo "未监听 FAIL"; fi

# ---------- 公网 IP 提示 ----------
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
