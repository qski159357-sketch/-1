# 智膳校园 · 校园用餐系统（外卖配送 + 食堂点评 + AI 智能客服）

本项目严格按照 [3-0基础带你入行AI_Linux运维_项目部署上线.pdf](file:///home/antigravity/upload/9c7a3616-5d76-4be4-8bbb-c21e7443cf61/3-0基础带你入行AI_Linux运维_项目部署上线.pdf) 的企业级 Linux 运维架构完成构建，包含**学生点餐/外卖/点评端**与**食堂管理后台/运维大屏**两端。

## 1. 部署架构与节点规划（对齐 PPT）

| 节点 | 主机名 | 部署服务 | 端口 | 对应目录 / 产物 |
| :--- | :--- | :--- | :--- | :--- |
| **node1** | `node1.itcast.cn` | MySQL 8.0 + Redis | `3306` / `6379` | `sql/campus-dining.sql` |
| **node2** | `node2.itcast.cn` | Java Spring Boot 后端 | `8080` | `backend/target/campus-dining-admin.jar` |
| **node3** | `node3.itcast.cn` | Nginx 前端 + `/prod-api/` 反向代理 | `80` (Docker 映射 `8088`) | `frontend/dist` + `nginx/nginx.conf` |
| **ai-node** | `ai-node.itcast.cn` | 私有化智能客服 (ChatGLM-6B 兼容) | `8000` | `ai-service/api.py` |

## 2. 本地一键启动（Docker Compose 四节点仿真）

```bash
cd /home/antigravity/campus-dining
docker compose up -d --build
bash deploy/check-cluster.sh 127.0.0.1 127.0.0.1 127.0.0.1 127.0.0.1 8088
```

## 3. 阿里云 ECS 真实多节点部署步骤（完全对应 PPT）

1. **申请 3 台同一地域与可用区的 ECS（2核4G+）**，分别执行：
   ```bash
   bash deploy/01-init-nodes.sh node1   # 节点1
   bash deploy/01-init-nodes.sh node2   # 节点2
   bash deploy/01-init-nodes.sh node3   # 节点3
   ```
2. **节点 1（MySQL + Redis + 导入 SQL）**：
   上传 `sql/campus-dining.sql` 到 `/opt/campus/sql/`，运行：
   ```bash
   bash deploy/02-node1-mysql-redis.sh /opt/campus/sql/campus-dining.sql
   ```
3. **接入阿里云 OSS 与百度千帆大模型**：
   使用 7-Zip 打开 `backend/target/campus-dining-admin.jar` → `BOOT-INF/classes/application-prod.yml`，替换 `oss` 与 `baidu` 配置项（或通过环境变量注入）。
4. **节点 2（JDK + screen 后台运行 Jar 包）**：
   上传 `campus-dining-admin.jar` 到 `/opt/campus/backend/`，运行：
   ```bash
   bash deploy/03-node2-backend.sh
   ```
5. **节点 3（Nginx + 前端 dist + 反向代理）**：
   上传 `frontend/dist` 与 `nginx/nginx.conf`，传入 `node2` 内网 IP 运行：
   ```bash
   bash deploy/04-node3-nginx.sh <node2内网IP> ./dist ./nginx.conf
   ```
6. **GPU 节点（可选，私有化 ChatGLM-6B 智能客服）**：
   ```bash
   bash deploy/05-gpu-chatglm.sh
   ```
7. **集群连通性巡检**：
   ```bash
   bash deploy/check-cluster.sh <node1_ip> <node2_ip> <node3_ip> <ai_ip> 80
   ```
