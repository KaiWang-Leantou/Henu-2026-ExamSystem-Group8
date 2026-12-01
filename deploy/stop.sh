#!/usr/bin/env bash
# ============================================================
#  stop.sh —— 停止 Tomcat 和 MariaDB
#
#  ★★★ 顺序很重要 ★★★
#  必须先停 Tomcat（应用），再停 MariaDB（数据库）。
#  反过来会让连接池报一堆错，Tomcat 可能卡住不退。
#
#  ★★★ 停止 EC2 实例之前一定要先跑这个脚本 ★★★
#  直接「停止实例」等于硬拔电源，InnoDB 里未落盘的数据
#  会导致崩溃恢复失败，严重时表损坏、数据丢失。
#
#  用法：bash stop.sh
# ============================================================
set -uo pipefail

# ---------- 定位 CATALINA_HOME（与 start.sh 一致）----------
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

# ---------- JAVA_HOME（优先 JDK 根目录）----------
if [ -z "${JAVA_HOME:-}" ]; then
    JAVA_BIN="$(command -v javac || command -v java || true)"
    if [ -n "$JAVA_BIN" ]; then
        JAVA_HOME="$(dirname "$(dirname "$(readlink -f "$JAVA_BIN")")")"
        if [ "$(basename "$JAVA_HOME")" = "jre" ]; then
            JAVA_HOME="$(dirname "$JAVA_HOME")"
        fi
    fi
fi
export JAVA_HOME

echo "============================================================"
echo " 上机考试系统 —— 停止"
echo "============================================================"
echo "  CATALINA_HOME: $CATALINA_HOME"
echo

# ---------- 1. 停止 Tomcat ----------
echo "[1/4] 停止 Tomcat ..."
if [ ! -d "$CATALINA_HOME" ]; then
    echo "      [SKIP] 找不到 $CATALINA_HOME"
elif [ ! -f "$CATALINA_HOME/bin/shutdown.sh" ]; then
    echo "      [SKIP] 不是有效的 Tomcat 目录"
else
    if [ ! -x "$CATALINA_HOME/bin/shutdown.sh" ]; then
        chmod +x "$CATALINA_HOME"/bin/*.sh 2>/dev/null || true
    fi
    "$CATALINA_HOME/bin/shutdown.sh" 2>/dev/null || true

    # 等待 8080 释放（最多 30 秒）
    for i in $(seq 1 30); do
        if ! ss -lnt 2>/dev/null | grep -q ':8080'; then
            break
        fi
        sleep 1
    done

    # 兜底：还在监听就强杀
    if ss -lnt 2>/dev/null | grep -q ':8080'; then
        echo "      正常关闭超时，尝试结束进程 ..."
        PIDS="$(ps -ef | grep '[c]atalina' | awk '{print $2}')"
        if [ -n "${PIDS:-}" ]; then
            echo "      kill -15 $PIDS"
            kill -15 $PIDS 2>/dev/null || true
            sleep 5
        fi
        if ss -lnt 2>/dev/null | grep -q ':8080'; then
            PIDS="$(ps -ef | grep '[c]atalina' | awk '{print $2}')"
            if [ -n "${PIDS:-}" ]; then
                echo "      仍然占用，kill -9"
                kill -9 $PIDS 2>/dev/null || true
                sleep 2
            fi
        fi
    fi
fi

echo -n "      验证 8080: "
if ss -lnt 2>/dev/null | grep -q ':8080'; then
    echo "仍在监听 ✗（需手工处理）"
else
    echo "已释放 OK"
fi
echo

# ---------- 2. 停止 MariaDB ----------
echo "[2/4] 停止 MariaDB ..."
if systemctl is-active --quiet mariadb; then
    sudo systemctl stop mariadb || true
    for i in $(seq 1 20); do
        if ! systemctl is-active --quiet mariadb; then
            break
        fi
        sleep 1
    done
else
    echo "      本来就没运行"
fi

# 注意：systemctl is-active 在服务停止时会输出 inactive，但退出码是 3（非 0）。
# 这里不能用 "|| echo unknown"，否则会把 inactive 和 unknown 两行都拼进变量，
# 导致后面的比较永远不相等、误报"仍在运行"。正确做法是只取第一行。
STATE="$(systemctl is-active mariadb 2>/dev/null || true)"
STATE="${STATE%%$'\n'*}"
if [ -z "$STATE" ]; then
    STATE="unknown"
fi

echo "      验证状态: $STATE"
if [ "$STATE" = "inactive" ]; then
    echo "      MariaDB 已停止 OK"
elif [ "$STATE" = "failed" ]; then
    echo "      [WARN] MariaDB 处于 failed 状态，请执行： sudo systemctl status mariadb"
else
    echo "      [WARN] MariaDB 状态异常（$STATE），请执行： sudo systemctl status mariadb"
fi

echo -n "      验证 3306: "
if ss -lnt 2>/dev/null | grep -q ':3306'; then
    echo "仍在监听 ✗（需手工处理）"
else
    echo "已释放 OK"
fi
echo

# ---------- 3. 汇总 ----------
echo "[3/4] 当前端口状态"
if ss -lnt 2>/dev/null | grep -E ':8080|:3306'; then
    echo "      ↑ 上面这些端口仍在监听，说明有服务没关干净"
else
    echo "      8080 / 3306 都没有监听 OK"
fi
echo

# ---------- 4. 提示 ----------
echo "[4/4] 完成"
echo
echo "============================================================"
echo " 服务已停止，现在可以安全地："
echo "   1. exit 退出 SSH"
echo "   2. AWS 控制台 → 右键实例 →【停止实例】"
echo "   3. 回到 AWS Academy Learner Lab 页面 → 点【End Lab】"
echo
echo " ⚠ 顺序不要颠倒：先停实例、再 End Lab。"
echo "============================================================"

# 最后兜底：还有端口在监听就返回非 0，避免误停实例
if ss -lnt 2>/dev/null | grep -qE ':8080|:3306'; then
    echo
    echo "!!! 警告：仍有端口在监听，请先解决再停 EC2 实例，否则可能损坏数据库 !!!"
    exit 1
fi
exit 0
