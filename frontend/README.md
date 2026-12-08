# frontend · Vite + Vue3 + TypeScript

## 运行

```bash
cd frontend
npm install          # 或 pnpm install
npm run dev          # http://127.0.0.1:5173
```

开发期 `/api` 会被代理到 `http://127.0.0.1:8080`，无需处理跨域。

## 构建

```bash
npm run build        # 产物在 dist/
npm run type-check   # 类型检查
```

## 目录

```
src/
├─ api/          axios 封装 + 接口函数
├─ assets/generated/   AI 生成的配图（12 张）
├─ router/       路由与守卫
├─ stores/       Pinia
├─ styles/       全局样式与设计变量
└─ views/        页面
```

## 配图

`src/assets/generated/` 下的 12 张图来自 `创新项目实践/前端配图/assets/`，命名与用途见
`创新项目实践/前端配图/图片清单.md`。重新生成走 `python 前端配图/generate.py`，不要手工改图。

## 已完成的骨架

- 登录页（三角色 Tab，使用真实头像素材）
- 前后端联通自检页（调用 `/api/ping`，显示服务器时间/时区/客户端 IPv4）
- 404 页
- 路由、Pinia、axios 拦截器
